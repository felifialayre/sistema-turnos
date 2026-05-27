import { useClientAuth as useAuth } from "@/models/auth/AuthContext";

export default function PersonalInfoSection() {
  const { user } = useAuth();
  const nombre = user?.nombre?.split(" ")[0] ?? "";
  const apellido = user?.nombre?.split(" ").slice(1).join(" ") ?? "";
  const email = user?.username ?? "";

  const field = (label: string, defaultValue: string, type = "text") => (
    <div className="pt-form-group" style={{ marginBottom: 0 }}>
      <label className="pt-form-label">{label}</label>
      <input className="pt-form-input" defaultValue={defaultValue} type={type} readOnly />
    </div>
  );

  return (
    <div className="pt-card">
      <h2 style={{ fontSize: 16, fontWeight: 600, marginBottom: 16, color: "var(--pt-navy)" }}>Datos personales</h2>
      <div className="pt-grid-2">
        {field("Nombre", nombre)}
        {field("Apellido", apellido)}
        {field("Email", email, "email")}
      </div>
    </div>
  );
}
