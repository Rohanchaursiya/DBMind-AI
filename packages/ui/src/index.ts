// Public API of the design system. Apps import only from "@dbmind/ui".
export { cn } from "./lib/cn";

export { Avatar } from "./primitives/Avatar";
export { Badge, type BadgeProps } from "./primitives/Badge";
export { Button, type ButtonProps } from "./primitives/Button";
export { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "./primitives/Card";
export { Checkbox } from "./primitives/Checkbox";
export {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "./primitives/DropdownMenu";
export { Input, type InputProps } from "./primitives/Input";
export { PasswordInput } from "./primitives/PasswordInput";
export { Label, type LabelProps } from "./primitives/Label";
export { Select, type SelectProps } from "./primitives/Select";
export { Skeleton } from "./primitives/Skeleton";
export { Spinner } from "./primitives/Spinner";
export { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "./primitives/Table";
export { Tabs, TabsContent, TabsList, TabsTrigger } from "./primitives/Tabs";
export { toast, Toaster } from "./primitives/Toaster";

export { Alert } from "./patterns/Alert";
export { ConfirmDialog } from "./patterns/ConfirmDialog";
export { EmptyState } from "./patterns/EmptyState";
export { ErrorState } from "./patterns/ErrorState";
export { FormField } from "./patterns/FormField";
export { PageHeader } from "./patterns/PageHeader";
export { StatCard } from "./patterns/StatCard";
export { ThemeToggle } from "./patterns/ThemeToggle";

export {
  Sidebar,
  SidebarContent,
  SidebarFooter,
  SidebarHeader,
  SidebarItem,
  SidebarSection,
} from "./layout/Sidebar";
export { Logo, LogoMark } from "./brand/Logo";
export { IconTile } from "./primitives/IconTile";
export { Kbd } from "./primitives/Kbd";
export { Tooltip, TooltipProvider } from "./primitives/Tooltip";
export { Dialog, DialogContent, DialogDescription, DialogTitle, DialogTrigger } from "./primitives/Dialog";
export { ProgressRing } from "./primitives/ProgressRing";
export { useSidebarCollapsed } from "./layout/Sidebar";
