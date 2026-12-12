using System.Text.Json;

namespace BountyHunter.Core;

public sealed record GameTarget(string Minecraft, string Loader, string FabricApi, int JavaMajor);

public static class GameTargets
{
    public const string Legacy = "26.3";
    private static readonly IReadOnlyDictionary<string, GameTarget> Targets = Load();
    public static IReadOnlyCollection<string> Versions { get; } = Array.AsReadOnly(Targets.Keys.OrderByDescending(v => Version.Parse(v)).ToArray());
    public static string Latest => Versions.First();

    public static bool Supports(string? version) => version is not null && Targets.ContainsKey(version);
    public static GameTarget Get(string version) => Targets.TryGetValue(version, out var target)
        ? target : throw new InvalidDataException($"Minecraft {version}용으로 검증된 Bounty Hunter 빌드가 없습니다.");

    private static IReadOnlyDictionary<string, GameTarget> Load()
    {
        using var stream = typeof(GameTargets).Assembly.GetManifestResourceStream("BountyHunter.targets.json")
            ?? throw new InvalidDataException("Minecraft 지원 버전 목록 누락");
        var rows = JsonSerializer.Deserialize<GameTarget[]>(stream, new JsonSerializerOptions(JsonSerializerDefaults.Web))
            ?? throw new InvalidDataException("Minecraft 지원 버전 목록 손상");
        return rows.ToDictionary(row => row.Minecraft, StringComparer.Ordinal);
    }
}
