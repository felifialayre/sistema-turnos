import { useEffect, useState } from "react";

import { useAuth } from "@/models/auth/AuthContext";
import { api } from "@/services/apiClient";

interface ProviderProfile {
  nombre: string;
  username: string;
  rubro: string;
  nombreLocal: string | null;
  horarioApertura: string | null;
  horarioCierre: string | null;
}

export default function ProviderProfilePage() {
  const { user } = useAuth();
  const [profile, setProfile] = useState<ProviderProfile | null>(null);
  const [form, setForm] = useState({ nombreLocal: "", horarioApertura: "", horarioCierre: "" });
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    api.get<ProviderProfile>("/profile").then((data) => {
      setProfile(data);
      setForm({
        nombreLocal: data.nombreLocal ?? "",
        horarioApertura: data.horarioApertura ?? "",
        horarioCierre: data.horarioCierre ?? "",
      });
    });
  }, []);

  const handleSave = async () => {
    setSaving(true);
    setError("");
    setSaved(false);
    try {
      const updated = await api.put<ProviderProfile>("/profile", form);
      setProfile(updated);
      setSaved(true);
      setTimeout(() => setSaved(false), 3000);
    } catch {
      setError("No se pudo guardar el perfil.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div>
      <h1 className="h4 mb-4">Mi perfil</h1>

      <div className="row g-4">
        <div className="col-12 col-md-6">
          <div className="card border-0 shadow-sm">
            <div className="card-body p-4">
              <h2 className="h6 fw-semibold mb-3">Datos de la cuenta</h2>
              <div className="mb-3">
                <label className="form-label small fw-medium text-muted">Nombre</label>
                <input className="form-control" value={user?.nombre ?? ""} readOnly />
              </div>
              <div className="mb-0">
                <label className="form-label small fw-medium text-muted">Email</label>
                <input className="form-control" value={user?.username ?? ""} readOnly />
              </div>
            </div>
          </div>
        </div>

        <div className="col-12 col-md-6">
          <div className="card border-0 shadow-sm">
            <div className="card-body p-4">
              <h2 className="h6 fw-semibold mb-3">Datos del local</h2>
              <div className="mb-3">
                <label className="form-label small fw-medium">Nombre del local</label>
                <input
                  className="form-control"
                  placeholder="Ej: Peluquería Mailen"
                  value={form.nombreLocal}
                  onChange={(e) => setForm({ ...form, nombreLocal: e.target.value })}
                />
              </div>
              <div className="row g-2 mb-4">
                <div className="col-6">
                  <label className="form-label small fw-medium">Horario de apertura</label>
                  <input
                    type="time"
                    className="form-control"
                    value={form.horarioApertura}
                    onChange={(e) => setForm({ ...form, horarioApertura: e.target.value })}
                  />
                </div>
                <div className="col-6">
                  <label className="form-label small fw-medium">Horario de cierre</label>
                  <input
                    type="time"
                    className="form-control"
                    value={form.horarioCierre}
                    onChange={(e) => setForm({ ...form, horarioCierre: e.target.value })}
                  />
                </div>
              </div>
              {error && <div className="alert alert-danger py-2 small">{error}</div>}
              {saved && <div className="alert alert-success py-2 small">Perfil guardado correctamente.</div>}
              <button
                className="btn btn-primary w-100"
                onClick={handleSave}
                disabled={saving || !profile}
              >
                {saving ? "Guardando..." : "Guardar cambios"}
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}