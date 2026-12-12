using System.Text.Json;
using BountyHunter.Core;

internal static partial class Program
{
    private static async Task TargetTests()
    {
        var legacy = Fixture();
        var modern = Fixture(30, "26.4");
        var root = Temp();
        try
        {
            var oldInstall = CreateMinecraft(root);
            WriteVanilla(root, modern.Manifest.MinecraftVersion);
            var newInstall = new Installation(root, minecraft: modern.Manifest.MinecraftVersion);
            Check(oldInstall.Instance != newInstall.Instance && oldInstall.ProfileKey != newInstall.ProfileKey, "each Minecraft version has its own game directory and profile");
            using var oldDownloads = new Downloads(new FakeHttp(legacy.Data));
            using var newDownloads = new Downloads(new FakeHttp(modern.Data));
            await new Installer(oldDownloads, () => {}).Install(oldInstall, legacy.Manifest);
            var saves = Path.Combine(oldInstall.Instance, "saves", "old");
            Directory.CreateDirectory(saves);
            File.WriteAllText(Path.Combine(saves, "level.dat"), "old world");
            var original = Snapshot(Directory.EnumerateFiles(oldInstall.Instance, "*", SearchOption.AllDirectories));
            await new Installer(newDownloads, () => {}).Install(newInstall, modern.Manifest);
            Check(newInstall.Healthy(modern.Manifest) && oldInstall.Healthy(legacy.Manifest) && Same(original), "26.4 install preserves 26.3 saves, mod and profile");
            await RejectAsync(() => new Installer(newDownloads, () => {}).Install(oldInstall, modern.Manifest), "26.4 manifest cannot install in 26.3 scope");
            Check(Same(original), "rejected cross-version update leaves 26.3 installation untouched");
            var profile = AddProfile(root, oldInstall.Instance);
            AddProfile(root, oldInstall.Instance, "wrong-shared-directory", modern.Manifest.LoaderVersion, minecraft: modern.Manifest.MinecraftVersion);
            Reject(() => new Installation(root, profile).ValidateExistingMinecraft(), "different Minecraft profiles sharing a gameDir blocked");

            object Release(ReleaseManifest manifest) => new {
                tag_name = manifest.Tag, draft = false, prerelease = true,
                assets = new[] { "manifest.json", "BountyHunter-Setup.exe", "BountyHunter-Setup.exe.sha256", "SHA256SUMS.txt", "fabric-profile.json", "bountyhunter-test.jar" }
                    .Select(name => new { name, state = "uploaded", browser_download_url = $"https://github.com/{ReleaseManifest.Repository}/releases/download/{manifest.Tag}/{name}" })
            };
            var listing = new Dictionary<string, byte[]> {
                [$"https://api.github.com/repos/{ReleaseManifest.Repository}/releases?per_page=100&page=1"] = JsonSerializer.SerializeToUtf8Bytes(new[] { Release(modern.Manifest), Release(legacy.Manifest) })
            };
            foreach (var manifest in new[] { legacy.Manifest, modern.Manifest })
                listing[$"https://github.com/{ReleaseManifest.Repository}/releases/download/{manifest.Tag}/manifest.json"] = JsonSerializer.SerializeToUtf8Bytes(manifest, ReleaseManifest.Json);
            using var releases = new Downloads(new FakeHttp(listing));
            var client = new ReleaseClient(releases);
            Check((await client.Latest("26.3")).Tag == legacy.Manifest.Tag && (await client.Latest("26.4")).Tag == modern.Manifest.Tag, "lookup selects only the requested Minecraft branch regardless of build number");
            await RejectAsync(() => client.Latest("26.4.1-rc-1"), "unsupported release candidate is not installed");
        }
        finally { Directory.Delete(root, true); }
    }
}
