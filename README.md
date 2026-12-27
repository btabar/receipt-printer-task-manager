Receipt printer task manager CLI (Node.js / TypeScript).

## Setup

```
npm install
npm run build
```

## Usage

```
node dist/main.js -s <style> -m "<message>" -d <dueDate>
```

Or during development (no build step):

```
npm run dev -- -s <style> -m "<message>" -d <dueDate>
```

The printer is addressed by name (see `src/config.ts`, `PRINTER_NAME`) via the
Windows print spooler, sending raw ESC/POS bytes through a small PowerShell
winspool shim (`src/printerAdapter.ts`) — no native Node build tools required.

Command:

Priority:
Urgent - u
High - h
Normal - n
Low - l

Complexity:
Doozy - d
Complex - c
Not too bad - n
Easy peezy - e
Unknown - u
