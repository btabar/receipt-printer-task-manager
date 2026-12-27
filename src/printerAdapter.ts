import type { Adapter } from "escpos";
import { spawnSync } from "child_process";
import { mkdtempSync, rmSync, writeFileSync } from "fs";
import { tmpdir } from "os";
import { join } from "path";

// Sends a RAW print job to a named Windows printer queue via winspool.drv,
// since no native Node printer binding is available without VS build tools.
const PRINT_RAW_SCRIPT = `
param(
    [Parameter(Mandatory = $true)][string]$PrinterName,
    [Parameter(Mandatory = $true)][string]$FilePath
)

Add-Type -Namespace RawPrinting -Name Helper -MemberDefinition @"
[StructLayout(LayoutKind.Sequential, CharSet = CharSet.Unicode)]
public struct DOCINFOA {
    [MarshalAs(UnmanagedType.LPWStr)] public string pDocName;
    [MarshalAs(UnmanagedType.LPWStr)] public string pOutputFile;
    [MarshalAs(UnmanagedType.LPWStr)] public string pDataType;
}

[DllImport("winspool.drv", EntryPoint = "OpenPrinterW", SetLastError = true, CharSet = CharSet.Unicode)]
public static extern bool OpenPrinter(string pPrinterName, out IntPtr phPrinter, IntPtr pDefault);

[DllImport("winspool.drv", EntryPoint = "ClosePrinter", SetLastError = true)]
public static extern bool ClosePrinter(IntPtr hPrinter);

[DllImport("winspool.drv", EntryPoint = "StartDocPrinterW", SetLastError = true, CharSet = CharSet.Unicode)]
public static extern int StartDocPrinter(IntPtr hPrinter, int level, [In] ref DOCINFOA di);

[DllImport("winspool.drv", EntryPoint = "EndDocPrinter", SetLastError = true)]
public static extern bool EndDocPrinter(IntPtr hPrinter);

[DllImport("winspool.drv", EntryPoint = "StartPagePrinter", SetLastError = true)]
public static extern bool StartPagePrinter(IntPtr hPrinter);

[DllImport("winspool.drv", EntryPoint = "EndPagePrinter", SetLastError = true)]
public static extern bool EndPagePrinter(IntPtr hPrinter);

[DllImport("winspool.drv", EntryPoint = "WritePrinter", SetLastError = true)]
public static extern bool WritePrinter(IntPtr hPrinter, IntPtr pBytes, int dwCount, out int dwWritten);
"@

$bytes = [System.IO.File]::ReadAllBytes($FilePath)
$hPrinter = [IntPtr]::Zero

if (-not [RawPrinting.Helper]::OpenPrinter($PrinterName, [ref]$hPrinter, [IntPtr]::Zero)) {
    throw "Failed to open printer '$PrinterName' (Win32 error $([System.Runtime.InteropServices.Marshal]::GetLastWin32Error()))"
}

try {
    $docInfo = New-Object RawPrinting.Helper+DOCINFOA
    $docInfo.pDocName = "receipt-ticket"
    $docInfo.pDataType = "RAW"

    $jobId = [RawPrinting.Helper]::StartDocPrinter($hPrinter, 1, [ref]$docInfo)
    if ($jobId -eq 0) {
        throw "StartDocPrinter failed (Win32 error $([System.Runtime.InteropServices.Marshal]::GetLastWin32Error()))"
    }

    try {
        if (-not [RawPrinting.Helper]::StartPagePrinter($hPrinter)) {
            throw "StartPagePrinter failed (Win32 error $([System.Runtime.InteropServices.Marshal]::GetLastWin32Error()))"
        }

        $unmanagedBytes = [System.Runtime.InteropServices.Marshal]::AllocHGlobal($bytes.Length)
        try {
            [System.Runtime.InteropServices.Marshal]::Copy($bytes, 0, $unmanagedBytes, $bytes.Length)
            $written = 0
            if (-not [RawPrinting.Helper]::WritePrinter($hPrinter, $unmanagedBytes, $bytes.Length, [ref]$written)) {
                throw "WritePrinter failed (Win32 error $([System.Runtime.InteropServices.Marshal]::GetLastWin32Error()))"
            }
        } finally {
            [System.Runtime.InteropServices.Marshal]::FreeHGlobal($unmanagedBytes)
        }

        [RawPrinting.Helper]::EndPagePrinter($hPrinter) | Out-Null
    } finally {
        [RawPrinting.Helper]::EndDocPrinter($hPrinter) | Out-Null
    }
} finally {
    [RawPrinting.Helper]::ClosePrinter($hPrinter) | Out-Null
}
`;

export class WindowsRawPrinterAdapter implements Adapter {
  private readonly printerName: string;
  private buffer: Buffer = Buffer.alloc(0);

  constructor(printerName: string) {
    this.printerName = printerName;
  }

  open(callback?: (error: Error | null) => void): this {
    callback?.(null);
    return this;
  }

  write(data: Buffer, callback: (error?: Error | null) => void): this {
    this.buffer = Buffer.concat([this.buffer, data]);
    callback(null);
    return this;
  }

  close(callback?: (error?: Error | null) => void): this {
    try {
      this.sendToPrinter(this.buffer);
      this.buffer = Buffer.alloc(0);
      callback?.(null);
    } catch (error) {
      callback?.(error as Error);
    }
    return this;
  }

  private sendToPrinter(data: Buffer): void {
    const dir = mkdtempSync(join(tmpdir(), "receipt-printer-"));
    const dataPath = join(dir, "ticket.bin");
    const scriptPath = join(dir, "print-raw.ps1");

    try {
      writeFileSync(dataPath, data);
      writeFileSync(scriptPath, PRINT_RAW_SCRIPT);

      const result = spawnSync(
        "powershell.exe",
        [
          "-NoProfile",
          "-NonInteractive",
          "-ExecutionPolicy",
          "Bypass",
          "-File",
          scriptPath,
          "-PrinterName",
          this.printerName,
          "-FilePath",
          dataPath,
        ],
        { encoding: "utf8" },
      );

      if (result.status !== 0) {
        throw new Error(
          `Failed to print to "${this.printerName}": ${result.stderr || result.stdout}`,
        );
      }
    } finally {
      rmSync(dir, { recursive: true, force: true });
    }
  }
}
