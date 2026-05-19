import { useEffect, useState } from "react";

import { employeesApi } from "@/services/employeesApi";
import type { Employee, EmployeeAvailabilityConfig, EmployeeAvailabilityImpact } from "@/services/types";

import { dayLabels, getErrorMessage } from "../../../components/EmployeesComponents/utils/utils";

export function useAvailabilityModal() {
  const [employee, setEmployee] = useState<Employee | null>(null);
  const [configs, setConfigs] = useState<EmployeeAvailabilityConfig[]>([]);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [checkingImpact, setCheckingImpact] = useState(false);
  const [impact, setImpact] = useState<EmployeeAvailabilityImpact | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!employee) return;

    setLoading(true);
    setError(null);
    setImpact(null);

    employeesApi
      .availability(employee.id)
      .then((data) =>
        setConfigs([...data].sort((firstConfig, secondConfig) => firstConfig.dayOfWeek - secondConfig.dayOfWeek)),
      )
      .catch((err) => setError(getErrorMessage(err, "Error al cargar disponibilidad")))
      .finally(() => setLoading(false));
  }, [employee]);

  const open = (employee: Employee) => setEmployee(employee);

  const close = () => {
    setEmployee(null);
    setImpact(null);
    setError(null);
  };

  const updateConfig = (dayOfWeek: number, patch: Partial<EmployeeAvailabilityConfig>) => {
    setImpact(null);
    setConfigs((current) =>
      current.map((config) => (config.dayOfWeek === dayOfWeek ? { ...config, ...patch } : config)),
    );
  };

  const validate = (): string | null => {
    const invalid = configs.find(
      (config) =>
        config.pauseMinutes < 0 ||
        (config.active && (!config.startTime || !config.endTime || config.endTime <= config.startTime)),
    );
    if (invalid) {
      return "Revisá que los horarios activos tengan fin posterior al inicio y pausa válida.";
    }

    for (const config of configs) {
      if (!config.active) continue;
      const label = dayLabels[config.dayOfWeek - 1];

      if (!config.startTime || !config.endTime) {
        return `Completá los horarios de inicio y fin para el ${label}.`;
      }

      const [startHour, startMinute] = config.startTime.split(":").map(Number);
      const [endHour, endMinute] = config.endTime.split(":").map(Number);
      let durationMinutes = endHour * 60 + endMinute - (startHour * 60 + startMinute);
      if (durationMinutes < 0) durationMinutes += 24 * 60;

      if (durationMinutes === 0) return `El inicio y fin no pueden ser iguales en el ${label}.`;
      if (config.pauseMinutes < 0) return `La pausa no puede ser negativa en el ${label}.`;
      if (config.pauseMinutes >= durationMinutes) {
        return `La pausa (${config.pauseMinutes} min) no puede ser mayor o igual a la duración del turno (${durationMinutes} min) en el ${label}.`;
      }

      if (config.hasBreak) {
        if (!config.breakStartTime || !config.breakEndTime) {
          return `Completá los horarios de almuerzo para el ${label}.`;
        }
        if (config.breakEndTime <= config.breakStartTime) {
          return `El fin del almuerzo debe ser posterior al inicio en el ${label}.`;
        }
        if (config.breakStartTime < config.startTime || config.breakEndTime > config.endTime) {
          return `El almuerzo debe estar dentro del horario laboral en el ${label}.`;
        }
      }
    }
    return null;
  };

  const save = async () => {
    if (!employee) return;
    setError(null);

    const validationError = validate();
    if (validationError) {
      setError(validationError);
      return;
    }

    if (!impact) {
      setCheckingImpact(true);
      try {
        const result = await employeesApi.availabilityImpact(employee.id, configs);
        if (result.affectedFutureAppointments > 0) {
          setImpact(result);
          return;
        }
      } catch (err) {
        setError(getErrorMessage(err, "Error al consultar turnos afectados"));
        return;
      } finally {
        setCheckingImpact(false);
      }
    }

    setSaving(true);
    try {
      await employeesApi.updateAvailability(employee.id, configs);
      close();
    } catch (err) {
      setError(getErrorMessage(err, "Error al guardar disponibilidad"));
    } finally {
      setSaving(false);
    }
  };

  return {
    employee,
    configs,
    loading,
    saving,
    checkingImpact,
    impact,
    error,
    open,
    close,
    updateConfig,
    save,
  };
}
