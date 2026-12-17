// Public API of the design system. Apps import only from "@dbmind/ui".
export { cn } from "./lib/cn";

export { Avatar } from "./primitives/Avatar";
export { Badge, type BadgeProps } from "./primitives/Badge";
export { Button, type ButtonProps } from "./primitives/Button";
export { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "./primitives/Card";
export {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "./primitives/DropdownMenu";
export { Input, type InputProps } from "./primitives/Input";
export { Label, type LabelProps } from "./primitives/Label";
export { Skeleton } from "./primitives/Skeleton";
export { Spinner } from "./primitives/Spinner";
export { toast, Toaster } from "./primitives/Toaster";

export { Alert } from "./patterns/Alert";
export { ConfirmDialog } from "./patterns/ConfirmDialog";
export { EmptyState } from "./patterns/EmptyState";
export { ErrorState } from "./patterns/ErrorState";
export { FormField } from "./patterns/FormField";
export { PageHeader } from "./patterns/PageHeader";

export {
  Sidebar,
  SidebarContent,
  SidebarFooter,
  SidebarHeader,
  SidebarItem,
  SidebarSection,
} from "./layout/Sidebar";
