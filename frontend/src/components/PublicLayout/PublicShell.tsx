import { type ReactNode } from "react";

import "@/styles/publicTheme.css";
import PublicNav from "./PublicNav";

interface PublicShellProps {
  children: ReactNode;
  authenticated?: boolean;
  userInitials?: string;
}

export default function PublicShell({ children, authenticated, userInitials }: PublicShellProps) {
  return (
    <div className="pt-scope">
      <PublicNav authenticated={authenticated} userInitials={userInitials} />
      {children}
    </div>
  );
}
