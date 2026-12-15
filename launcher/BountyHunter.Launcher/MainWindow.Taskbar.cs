using System.Diagnostics;
using System.Runtime.InteropServices;
using System.Windows.Interop;

namespace BountyHunter.Launcher;

public partial class MainWindow
{
    private IntPtr taskbarSmall, taskbarLarge;
    private const uint WmSetIcon = 0x0080, WmGetIcon = 0x007F;

    [DllImport("user32.dll", CharSet = CharSet.Unicode)]
    private static extern IntPtr SendMessage(IntPtr hwnd, uint message, IntPtr wParam, IntPtr lParam);

    private void InstallTaskbarIcons()
    {
        if (taskbarSmall != IntPtr.Zero || taskbarLarge != IntPtr.Zero) return;
        var hwnd = new WindowInteropHelper(this).Handle;
        var large = new IntPtr[1];
        var small = new IntPtr[1];
        var count = ExtractIconEx(Environment.ProcessPath!, 0, large, small, 1);
        taskbarLarge = large[0];
        taskbarSmall = small[0];
        if (count is 0 or uint.MaxValue || taskbarLarge == IntPtr.Zero || taskbarSmall == IntPtr.Zero)
        {
            ReleaseTaskbarIcons();
            Debug.WriteLine("Bounty Hunter PE icon unavailable; using WPF Window.Icon");
            return;
        }
        // The WPF pack URI supplies the title-bar image; the native HWND also
        // advertises both PE icon sizes to Explorer and Alt+Tab.
        SendMessage(hwnd, WmSetIcon, IntPtr.Zero, taskbarSmall);
        SendMessage(hwnd, WmSetIcon, new IntPtr(1), taskbarLarge);
    }

    private bool HasNativeTaskbarIcons()
    {
        var hwnd = new WindowInteropHelper(this).Handle;
        return taskbarSmall != IntPtr.Zero && taskbarLarge != IntPtr.Zero
            && SendMessage(hwnd, WmGetIcon, IntPtr.Zero, IntPtr.Zero) == taskbarSmall
            && SendMessage(hwnd, WmGetIcon, new IntPtr(1), IntPtr.Zero) == taskbarLarge;
    }

    private void ReleaseTaskbarIcons()
    {
        if (taskbarSmall != IntPtr.Zero) DestroyIcon(taskbarSmall);
        if (taskbarLarge != IntPtr.Zero && taskbarLarge != taskbarSmall) DestroyIcon(taskbarLarge);
        taskbarSmall = taskbarLarge = IntPtr.Zero;
    }
}
