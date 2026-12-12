using System.IO;
using System.Diagnostics;
using System.Windows;
using BountyHunter.Core;

namespace BountyHunter.Launcher;
public partial class App : Application
{
    protected override async void OnStartup(StartupEventArgs e)
    {
        base.OnStartup(e);
        var acceptance = e.Args.Contains("--ui-acceptance");
        var publicTest = Array.IndexOf(e.Args, "--verify-public-upgrade");
        var smoke = publicTest >= 0 || e.Args.Contains("--smoke-test") || acceptance;
        var window = new MainWindow(smoke);
        MainWindow = window;
        window.Show();
        if (!smoke) return;
        try
        {
            // Published single EXE must construct and render its real WPF window.
            await window.Dispatcher.InvokeAsync(() => window.UpdateLayout(), System.Windows.Threading.DispatcherPriority.Render);
            if (publicTest >= 0) { await window.VerifyPublicUpgrade(e.Args[publicTest + 1]); Shutdown(0); return; }
            using var downloads = new Downloads();
            var fixtureIndex = Array.IndexOf(e.Args, "--manifest");
            var gameIndex = Array.IndexOf(e.Args, "--minecraft");
            ReleaseManifest manifest = fixtureIndex >= 0
                ? ReleaseManifest.Parse(File.ReadAllText(e.Args[fixtureIndex + 1]))
                : await new ReleaseClient(downloads).Latest(gameIndex >= 0 ? e.Args[gameIndex + 1] : GameTargets.Latest);
            if (acceptance)
            {
                var rootIndex = Array.IndexOf(e.Args, "--existing-root");
                if (rootIndex < 0 || fixtureIndex < 0) throw new IOException("UI acceptance requires isolated manifest and root fixtures");
                await window.RunVisualAcceptance(manifest, e.Args[rootIndex + 1]);
                Shutdown(0); return;
            }
            window.ShowSmokeManifest(manifest);
            var existingIndex = Array.IndexOf(e.Args, "--existing-root");
            if (existingIndex >= 0) window.ShowSmokeExisting(manifest, e.Args[existingIndex + 1]);
            await window.Dispatcher.InvokeAsync(() => window.UpdateLayout(), System.Windows.Threading.DispatcherPriority.Render);
            var bmp = new System.Windows.Media.Imaging.RenderTargetBitmap((int)window.ActualWidth, (int)window.ActualHeight, 96, 96, System.Windows.Media.PixelFormats.Pbgra32);
            bmp.Render(window);
            var encoder = new System.Windows.Media.Imaging.PngBitmapEncoder();
            encoder.Frames.Add(System.Windows.Media.Imaging.BitmapFrame.Create(bmp));
            using (var output = File.Create("launcher-smoke.png")) encoder.Save(output);
            File.WriteAllText("launcher-smoke.txt", "PASS: WPF initialized, rendered, manifest parsed: " + manifest.Tag + (existingIndex >= 0 ? " · existing profile selection and mode switching verified" : ""));
            Shutdown(0);
        }
        catch (Exception error) { File.WriteAllText("launcher-smoke.txt", error.ToString()); Shutdown(1); }
    }
}
