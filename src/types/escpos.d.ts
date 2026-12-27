declare module "escpos" {
  export interface Adapter {
    open(callback?: (error: Error | null) => void): Adapter;
    write(data: Buffer, callback: (error?: Error | null) => void): Adapter;
    close(callback?: (error?: Error | null) => void, options?: unknown): Adapter;
  }

  export type TextAlign = "LT" | "CT" | "RT";

  export class Printer {
    constructor(adapter: Adapter, options?: { encoding?: string });

    feed(lines?: number): this;
    align(align: TextAlign): this;
    size(width: number, height: number): this;
    setReverseColors(reverse: boolean): this;
    text(content: string, encoding?: string): this;
    println(content: string, encoding?: string): this;
    cut(part?: boolean, feed?: number): this;
    close(callback?: (error?: Error | null) => void, options?: unknown): this;
    flush(callback?: (error?: Error | null) => void): this;
  }
}
