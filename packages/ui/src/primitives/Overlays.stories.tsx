import type { Meta, StoryObj } from "@storybook/react-vite";
import { Button } from "./Button";
import { Dialog, DialogContent, DialogDescription, DialogTitle, DialogTrigger } from "./Dialog";
import { Kbd } from "./Kbd";
import { PasswordInput } from "./PasswordInput";
import { ProgressRing } from "./ProgressRing";
import { Tooltip, TooltipProvider } from "./Tooltip";

const meta = { title: "Primitives/Overlays and controls" } satisfies Meta;
export default meta;
type Story = StoryObj<typeof meta>;

export const TooltipWithShortcut: Story = {
  render: () => (
    <TooltipProvider>
      <Tooltip
        content={
          <>
            Search <Kbd className="bg-transparent">⌘K</Kbd>
          </>
        }
      >
        <Button variant="outline">Hover or focus me</Button>
      </Tooltip>
    </TooltipProvider>
  ),
};

export const DialogExample: Story = {
  render: () => (
    <Dialog>
      <DialogTrigger asChild>
        <Button>Open dialog</Button>
      </DialogTrigger>
      <DialogContent className="grid gap-2 p-6">
        <DialogTitle className="text-lg font-semibold">A dialog</DialogTitle>
        <DialogDescription className="text-muted-foreground">
          Raised surface, focus trapped, Escape closes.
        </DialogDescription>
      </DialogContent>
    </Dialog>
  ),
};

export const Progress: Story = {
  render: () => (
    <div className="flex gap-4">
      {[0, 0.25, 0.75, 1].map((value) => (
        <ProgressRing key={value} value={value} label="Setup progress">
          {Math.round(value * 4)}/4
        </ProgressRing>
      ))}
    </div>
  ),
};

export const Password: Story = {
  render: () => (
    <div className="max-w-xs">
      <PasswordInput aria-label="Password" defaultValue="correct horse battery" />
    </div>
  ),
};

export const ButtonVariants: Story = {
  render: () => (
    <div className="flex flex-wrap gap-3">
      <Button>Primary</Button>
      <Button variant="subtle">Subtle</Button>
      <Button variant="gradient-outline">Gradient outline</Button>
      <Button variant="outline">Outline</Button>
      <Button variant="secondary">Secondary</Button>
      <Button variant="ghost">Ghost</Button>
      <Button variant="destructive">Destructive</Button>
    </div>
  ),
};
