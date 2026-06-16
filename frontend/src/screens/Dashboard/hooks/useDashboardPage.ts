import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";

import { useAuth } from "@/models/auth/AuthContext";
import { ApiError, api } from "@/services/apiClient";
import { employeesApi } from "@/services/employeesApi";
import { servicesApi } from "@/services/servicesApi";
import type { Employee, EmployeeAvailabilityImpact, Service } from "@/services/types";

export function useDashboardPage() {
  const { user, updateHasEmployees } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();

  const [perfilIncompleto, setPerfilIncompleto] = useState(false);
  const [showVerified, setShowVerified] = useState(false);
  const [showSetup, setShowSetup] = useState<"done" | "skip" | null>(null);
  const [services, setServices] = useState<Service[]>([]);
  const [totalServices, setTotalServices] = useState(0);
  const [providerProfile, setProviderProfile] = useState<Employee | null>(null);
  const [providerProfileLoading, setProviderProfileLoading] = useState(false);
  const [providerProfileError, setProviderProfileError] = useState<string | null>(null);
  const [showToggleModal, setShowToggleModal] = useState(false);
  const [toggleImpact, setToggleImpact] = useState<EmployeeAvailabilityImpact | null>(null);
  const [checkingToggle, setCheckingToggle] = useState(false);

  useEffect(() => {
    api
      .get<{ nombreLocal: string | null }>("/profile")
      .then((p) => setPerfilIncompleto(!p.nombreLocal))
      .catch(() => {});
  }, []);

  useEffect(() => {
    if (searchParams.get("verified") === "true") {
      setShowVerified(true);
      setSearchParams({}, { replace: true });
    }
    const setup = searchParams.get("setup");
    if (setup === "done" || setup === "skip") {
      setShowSetup(setup as "done" | "skip");
      setSearchParams({}, { replace: true });
    }
  }, [searchParams, setSearchParams]);

  useEffect(() => {
    servicesApi
      .list(0, 1000)
      .then((response) => {
        setServices(response.content);
        setTotalServices(response.totalElements);
      })
      .catch(() => {
        setServices([]);
        setTotalServices(0);
      });
  }, []);

  useEffect(() => {
    let mounted = true;

    employeesApi
      .providerProfile()
      .then((profile) => {
        if (!mounted) return;
        setProviderProfile(profile);
        if (profile.active) updateHasEmployees?.(true);
      })
      .catch((err) => {
        if (!mounted) return;
        if (err instanceof ApiError && err.status === 404) {
          setProviderProfile(null);
        }
      });

    return () => {
      mounted = false;
    };
  }, []);

  const activeServices = services.filter((s) => s.active).length;

  const toggleProviderProfile = async () => {
    setProviderProfileError(null);

    if (!providerProfile?.active) {
      setProviderProfileLoading(true);
      try {
        const updated = await employeesApi.activateProviderProfile();
        setProviderProfile(updated);
        updateHasEmployees?.(true);
      } catch (err) {
        setProviderProfileError(err instanceof Error ? err.message : "No se pudo actualizar tu perfil de atención.");
      } finally {
        setProviderProfileLoading(false);
      }
    } else {
      setShowToggleModal(true);
      setCheckingToggle(true);
      try {
        const impact = await employeesApi.deactivationImpact(String(providerProfile.id));
        setToggleImpact(impact);
      } catch {
        setProviderProfileError("Error al consultar impacto de desactivación.");
        setShowToggleModal(false);
      } finally {
        setCheckingToggle(false);
      }
    }
  };

  const confirmToggleProviderProfile = async () => {
    setProviderProfileLoading(true);
    setProviderProfileError(null);
    try {
      const updated = await employeesApi.deactivateProviderProfile();
      setProviderProfile(updated);
      setShowToggleModal(false);
      setToggleImpact(null);
    } catch (err) {
      setProviderProfileError(err instanceof Error ? err.message : "No se pudo actualizar tu perfil de atención.");
    } finally {
      setProviderProfileLoading(false);
    }
  };

  return {
    user,
    updateHasEmployees,
    perfilIncompleto,
    showVerified,
    setShowVerified,
    showSetup,
    setShowSetup,
    totalServices,
    activeServices,
    providerProfile,
    providerProfileLoading,
    providerProfileError,
    showToggleModal,
    setShowToggleModal,
    toggleImpact,
    setToggleImpact,
    checkingToggle,
    toggleProviderProfile,
    confirmToggleProviderProfile,
  };
}

export type UseDashboardPageReturn = ReturnType<typeof useDashboardPage>;
