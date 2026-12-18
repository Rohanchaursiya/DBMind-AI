import {
  Button,
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
  toast,
} from "@dbmind/ui";
import { getViewportForBounds, useReactFlow } from "@xyflow/react";
import { toPng, toSvg } from "html-to-image";
import { Download } from "lucide-react";

const PADDING = 0.1;
const MAX_SIDE = 4096;

/** Exports the whole diagram (not just the visible part) as PNG or SVG. Must render inside the diagram. */
export function ExportMenu({ fileName }: { fileName: string }) {
  const flow = useReactFlow();

  async function download(format: "png" | "svg") {
    const viewportElement = document.querySelector<HTMLElement>(".react-flow__viewport");
    if (!viewportElement) return;
    const bounds = flow.getNodesBounds(flow.getNodes());
    const width = Math.min(Math.ceil(bounds.width * (1 + PADDING * 2)), MAX_SIDE);
    const height = Math.min(Math.ceil(bounds.height * (1 + PADDING * 2)), MAX_SIDE);
    const viewport = getViewportForBounds(bounds, width, height, 0.1, 2, PADDING);
    const options = {
      width,
      height,
      backgroundColor: getComputedStyle(document.body).backgroundColor,
      style: {
        width: `${String(width)}px`,
        height: `${String(height)}px`,
        transform: `translate(${String(viewport.x)}px, ${String(viewport.y)}px) scale(${String(viewport.zoom)})`,
      },
    };
    try {
      const dataUrl =
        format === "png" ? await toPng(viewportElement, options) : await toSvg(viewportElement, options);
      const link = document.createElement("a");
      link.download = `${fileName}.${format}`;
      link.href = dataUrl;
      link.click();
    } catch {
      toast.error("The diagram could not be exported.");
    }
  }

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button variant="outline" size="sm" className="bg-surface">
          <Download aria-hidden /> Export
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent>
        <DropdownMenuItem onSelect={() => void download("png")}>PNG image</DropdownMenuItem>
        <DropdownMenuItem onSelect={() => void download("svg")}>SVG (vector)</DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
