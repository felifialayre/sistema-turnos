import { BrowserRouter } from "react-router-dom";
import { AuthProvider } from "@/models/auth/AuthContext";
import Navigation from "@/Navigation";

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Navigation />
      </AuthProvider>
    </BrowserRouter>
  );
}