import { BrowserRouter } from "react-router-dom";

import Navigation from "@/Navigation";
import { AuthProvider } from "@/models/auth/AuthContext";

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Navigation />
      </AuthProvider>
    </BrowserRouter>
  );
}
