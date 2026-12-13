using System.IO.Compression;
using System.Text.Json;
using System.Text.Json.Nodes;

namespace BountyHunter.Core;

public sealed class Installation
{
    public string Root { get; }
    public GameTarget Version { get; }
    public string Minecraft => Version.Minecraft;
    public string ManagedProfileName => $"Bounty Hunter {Minecraft}";
    public string Instance { get; }
    public string Control { get; }
    public FabricProfile? ExistingProfile { get; }
    public bool IsExisting => ExistingProfile is not null;
    public string TransactionRoot => IsExisting ? Instance : Root;
    public string BountyHunterTarget { get; }
    public IEnumerable<Payload> ManagedFiles(ReleaseManifest manifest) => IsExisting ? manifest.Files.Where(f => f.Role == "bountyhunter") : manifest.Files;
    public string ProfileKey => $"bountyhunter-managed-{Minecraft}";
    public string StatePath => SafePaths.Under(Control, "installed.json");
    public Installation(string root, FabricProfile? existing = null, string minecraft = GameTargets.Legacy)
    {
        if (!Path.IsPathFullyQualified(root) || root.StartsWith(@"\\")) throw new IOException("로컬 Minecraft 폴더를 선택해 주세요.");
        Root = Path.TrimEndingDirectorySeparator(Path.GetFullPath(root));
        SafePaths.NoLinks(Root);
        ExistingProfile = existing;
        Version = GameTargets.Get(existing?.MinecraftVersion ?? minecraft);
        if (existing is not null)
        {
            if (existing.Problem is not null) throw new IOException(existing.Problem);
            ExistingProfiles.Unchanged(Root, existing);
        }
        Instance = existing?.GameDirectory ?? SafePaths.Under(Root, $"instances/BountyHunter_{Minecraft}");
        Control = SafePaths.Under(Instance, IsExisting ? ".bountyhunter-existing" : ".bountyhunter");
        BountyHunterTarget = SafePaths.Under(Instance, "mods/bountyhunter-managed.jar");
        if (IsExisting)
        {
            var name = File.Exists(StatePath) ? JsonNode.Parse(File.ReadAllText(StatePath))?["managedJar"]?.GetValue<string>() : null;
            if (name is null)
            {
                var matches = ModCompatibility.JarPaths(this).Where(p => { SafePaths.NoLinks(p); return JarId(p) == "bountyhunter"; }).ToArray();
                if (matches.Length > 1) throw new IOException("Bounty Hunter JAR이 여러 개입니다. 자동 삭제하지 않습니다.");
                name = matches.Length == 1 ? Path.GetFileName(matches[0]) : "bountyhunter-managed.jar";
            }
            SafePaths.FileName(name);
            if (!name.EndsWith(".jar", StringComparison.OrdinalIgnoreCase)) throw new IOException("관리 대상 JAR 이름 오류");
            BountyHunterTarget = SafePaths.Under(Instance, "mods/" + name);
        }
    }
    public bool SharesBedDefense() => Directory.Exists(Path.Combine(Instance, ".beddefense-existing")) ||
        Directory.Exists(Path.Combine(Instance, ".beddefense")) ||
        ModCompatibility.JarPaths(this).Any(path => { SafePaths.NoLinks(path); return JarId(path) == "beddefense"; });
    public string[] ProfilePaths() => new[] { "launcher_profiles.json", "launcher_profiles_microsoft_store.json" }
        .Select(n => SafePaths.Under(Root, n)).Where(File.Exists).ToArray();
    public void ValidateExistingMinecraft()
    {
        if (!Directory.Exists(Root) || ProfilePaths().Length == 0)
            throw new IOException("공식 Minecraft Launcher 설치 정보를 찾지 못했습니다. 공식 런처를 설치·실행하거나 올바른 Minecraft 폴더를 선택해 주세요.");
        if (ExistingProfile is not null) ExistingProfiles.Unchanged(Root, ExistingProfile);
        // A Fabric profile with a different game version must not share this mods/saves directory.
        if (ExistingProfiles.Discover(Root).Any(p => p.Problem is null && p.MinecraftVersion != Minecraft
                && string.Equals(p.GameDirectory, Instance, StringComparison.OrdinalIgnoreCase)))
            throw new IOException("서로 다른 Minecraft 버전이 같은 게임 폴더를 사용합니다. 버전별로 별도 게임 폴더를 지정해 주세요.");
        if (IsExisting && !File.Exists(StatePath) && !File.Exists(SafePaths.Under(Control, "transaction.json")) && File.Exists(BountyHunterTarget))
        {
            var previous = ModCompatibility.Read(BountyHunterTarget).FirstOrDefault(x => x.Id == "bountyhunter");
            if (previous is not null && !FabricVersions.Matches(Minecraft, previous.Metadata["depends"]?["minecraft"]))
                throw new IOException("다른 Minecraft 버전의 Bounty Hunter가 이 폴더에 있습니다. 별도 설치 환경을 선택해 주세요.");
        }
        var vanilla = SafePaths.Under(Root, $"versions/{Minecraft}/{Minecraft}.json");
        var jar = SafePaths.Under(Root, $"versions/{Minecraft}/{Minecraft}.jar");
        if (!File.Exists(vanilla) || !File.Exists(jar))
            throw new IOException($"공식 런처에서 순정 Minecraft Java {Minecraft}을 한 번 실행하고 종료해 주세요. 게임과 Java {Version.JavaMajor}는 공식 런처가 준비합니다.");
        var doc = JsonNode.Parse(File.ReadAllText(vanilla));
        if (doc?["id"]?.GetValue<string>() != Minecraft || doc?["javaVersion"]?["majorVersion"]?.GetValue<int>() != Version.JavaMajor)
            throw new InvalidDataException($"Minecraft {Minecraft} / Java {Version.JavaMajor} 버전 정보가 일치하지 않습니다.");
        foreach (var p in ProfilePaths())
            if (JsonNode.Parse(File.ReadAllText(p))?["profiles"] is not JsonObject)
                throw new InvalidDataException("공식 런처 프로필 파일이 손상되었습니다. 자동으로 덮어쓰지 않습니다.");
    }
    public ReleaseManifest? Installed()
    {
        if (!File.Exists(StatePath)) return null;
        var manifest = ReleaseManifest.Parse(File.ReadAllText(StatePath));
        manifest.Validate(minecraft: Minecraft);
        return manifest;
    }
    public string Target(Payload file, ReleaseManifest manifest) => file.Role switch
    {
        "bountyhunter" => BountyHunterTarget,
        "fabricApi" => SafePaths.Under(Instance, "mods/fabric-api-managed.jar"),
        "fabricProfile" => SafePaths.Under(Root, $"versions/{manifest.VersionId}/{manifest.VersionId}.json"),
        "library" => SafePaths.Under(Root, "libraries/" + file.LibraryPath),
        _ => throw new InvalidDataException("지원하지 않는 파일")
    };
    private static readonly Lazy<string> BrandedProfileIcon = new(() =>
    {
        using var stream = typeof(Installation).Assembly.GetManifestResourceStream("BountyHunter.ProfileIcon.png")
            ?? throw new InvalidDataException("Bounty Hunter 프로필 아이콘 리소스 없음");
        using var bytes = new MemoryStream();
        stream.CopyTo(bytes);
        return "data:image/png;base64," + Convert.ToBase64String(bytes.ToArray());
    });
    private static bool NeedsManagedIcon(JsonNode? profile) =>
        profile?["icon"] is not JsonValue value || !value.TryGetValue<string>(out var icon) ||
        string.IsNullOrWhiteSpace(icon) || string.Equals(icon, "Emerald", StringComparison.Ordinal);

    public bool Healthy(ReleaseManifest manifest)
    {
        try
        {
            manifest.Validate(minecraft: Minecraft);
            foreach (var f in ManagedFiles(manifest)) Downloads.Verify(Target(f, manifest), f.Size, f.Sha256);
            if (IsExisting) { ModCompatibility.Check(this, manifest, BountyHunterTarget); return true; }
            foreach (var p in ProfilePaths())
            {
                var profile = JsonNode.Parse(File.ReadAllText(p))?["profiles"]?[ProfileKey];
                if (profile?["gameDir"]?.GetValue<string>() != Instance || profile?["lastVersionId"]?.GetValue<string>() != manifest.VersionId || NeedsManagedIcon(profile)) return false;
            }
            return ProfilePaths().Length > 0;
        }
        catch { return false; }
    }
    public byte[] UpdatedProfile(string path, ReleaseManifest manifest)
    {
        if (IsExisting) throw new IOException("기존 프로필은 변경할 수 없습니다.");
        var root = JsonNode.Parse(File.ReadAllText(path))?.AsObject() ?? throw new InvalidDataException("프로필 JSON 오류");
        var profiles = root["profiles"]?.AsObject() ?? throw new InvalidDataException("프로필 목록 없음");
        var existing = profiles[ProfileKey];
        if (existing is not null && (existing["gameDir"]?.GetValue<string>() != Instance || existing["name"]?.GetValue<string>() != ManagedProfileName))
            throw new IOException("Bounty Hunter 프로필 키가 다른 설치에서 사용 중입니다. 기존 프로필을 덮어쓰지 않습니다.");
        var p = existing?.DeepClone().AsObject() ?? new JsonObject();
        p["name"] = ManagedProfileName; p["type"] = "custom"; p["gameDir"] = Instance;
        p["lastVersionId"] = manifest.VersionId;
        if (NeedsManagedIcon(p)) p["icon"] = BrandedProfileIcon.Value;
        if (existing is null) p["created"] = DateTimeOffset.UtcNow.ToString("o");
        profiles[ProfileKey] = p;
        return System.Text.Encoding.UTF8.GetBytes(root.ToJsonString(ReleaseManifest.Json));
    }
    public void CheckModConflicts()
    {
        if (IsExisting) return; // Existing mode uses the full metadata preflight.
        var mods = SafePaths.Under(Instance, "mods");
        if (!Directory.Exists(mods)) return;
        foreach (var path in Directory.EnumerateFiles(mods, "*.jar"))
        {
            SafePaths.NoLinks(path);
            if (Path.GetFileName(path) is "bountyhunter-managed.jar" or "fabric-api-managed.jar") {
                var expected = Path.GetFileName(path) == "bountyhunter-managed.jar" ? "bountyhunter" : "fabric-api";
                if (JarId(path) != expected) throw new IOException("전용 경로에 다른 모드가 있어 보존합니다: " + path);
                continue;
            }
            string? id;
            try { id = JarId(path); }
            catch (InvalidDataException) { throw new IOException("읽을 수 없는 모드 JAR을 확인해 주세요: " + Path.GetFileName(path)); }
            if (id is "bountyhunter" or "fabric-api")
                throw new IOException("중복 모드를 발견했습니다. 이 전용 폴더의 파일을 다른 폴더로 옮겨 주세요: " + path);
        }
    }
    public string StateJson(ReleaseManifest manifest)
    {
        var node = JsonSerializer.SerializeToNode(manifest, ReleaseManifest.Json)!;
        if (IsExisting) node["managedJar"] = Path.GetFileName(BountyHunterTarget);
        return node.ToJsonString(ReleaseManifest.Json);
    }
    public static string? JarId(string path)
    {
        using var zip = ZipFile.OpenRead(path);
        var entry = zip.GetEntry("fabric.mod.json");
        if (entry is null) return null;
        if (entry.Length > 1024 * 1024) throw new InvalidDataException("모드 메타데이터 크기 초과");
        using var stream = entry.Open();
        using var doc = JsonDocument.Parse(stream);
        return doc.RootElement.GetProperty("id").GetString();
    }
    public static void ValidatePayload(string path, Payload file, ReleaseManifest manifest)
    {
        Downloads.Verify(path, file.Size, file.Sha256);
        if (file.Role is "bountyhunter" or "fabricApi")
        {
            using var zip = ZipFile.OpenRead(path);
            var entry = zip.GetEntry("fabric.mod.json") ?? throw new InvalidDataException("Fabric 모드 정보 없음");
            if (entry.Length > 1024 * 1024) throw new InvalidDataException("모드 정보 크기 초과");
            using var stream = entry.Open();
            using var doc = JsonDocument.Parse(stream);
            var r = doc.RootElement;
            if (r.GetProperty("id").GetString() != (file.Role == "bountyhunter" ? "bountyhunter" : "fabric-api") ||
                r.GetProperty("version").GetString() != (file.Role == "bountyhunter" ? manifest.ModVersion : manifest.FabricApiVersion))
                throw new InvalidDataException("모드 ID/버전 불일치");
            var mc = JsonNode.Parse(r.GetProperty("depends").GetProperty("minecraft").GetRawText());
            if (!FabricVersions.Matches(manifest.MinecraftVersion, mc)) throw new InvalidDataException("모드 Minecraft 호환성 오류");
        }
        else if (file.Role == "fabricProfile")
        {
            var root = JsonNode.Parse(File.ReadAllText(path)) ?? throw new InvalidDataException("Fabric 프로필 오류");
            if (root["id"]?.GetValue<string>() != manifest.VersionId || root["inheritsFrom"]?.GetValue<string>() != manifest.MinecraftVersion ||
                root["mainClass"]?.GetValue<string>() != "net.fabricmc.loader.impl.launch.knot.KnotClient") throw new InvalidDataException("Fabric 프로필 호환성 오류");
            var libraries = root["libraries"]?.AsArray() ?? throw new InvalidDataException("Fabric 라이브러리 없음");
            var names = new HashSet<string>(StringComparer.Ordinal);
            foreach (var node in libraries)
            {
                var name = node?["name"]?.GetValue<string>() ?? "";
                var parts = name.Split(':');
                if (parts.Length != 3) throw new InvalidDataException("Fabric 라이브러리 좌표 오류");
                var relative = $"{parts[0].Replace('.', '/')}/{parts[1]}/{parts[2]}/{parts[1]}-{parts[2]}.jar";
                if (!names.Add(relative) || !manifest.Files.Any(f => f.Role == "library" && f.LibraryPath == relative) || node?["url"]?.GetValue<string>() != "https://maven.fabricmc.net/")
                    throw new InvalidDataException("Fabric 라이브러리 출처 불일치");
            }
            if (names.Count != manifest.Files.Count(f => f.Role == "library")) throw new InvalidDataException("Fabric 라이브러리 목록 불일치");
        }
        else if (file.Role == "library") { using var zip = ZipFile.OpenRead(path); if (zip.Entries.Count == 0) throw new InvalidDataException("빈 라이브러리"); }
    }
}
