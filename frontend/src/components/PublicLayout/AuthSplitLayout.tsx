import { type ReactNode } from "react";

interface AuthSplitLayoutProps {
  side: ReactNode;
  children: ReactNode;
}

export default function AuthSplitLayout({ side, children }: AuthSplitLayoutProps) {
  return (
    <div className="pt-auth-layout">
      <div className="pt-auth-side">{side}</div>
      <div className="pt-auth-form">
        <div className="pt-auth-form-inner">{children}</div>
      </div>
    </div>
  );
}
