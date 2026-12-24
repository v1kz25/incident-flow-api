package dev.incidentflow.api.dto;

import java.util.Map;

/**
 * Resumen de incidentes visibles para el dashboard.
 *
 * @param total                      total de incidentes que cumplen el filtro
 * @param byStatus                   recuento por estado
 * @param bySeverity                 recuento por severidad
 * @param unassigned                 incidentes sin responsable
 * @param withPostmortem             incidentes resueltos con postmortem
 * @param resolvedWithoutPostmortem  incidentes resueltos sin postmortem
 */
public record DashboardResponse(
        long total,
        Map<String, Long> byStatus,
        Map<String, Long> bySeverity,
        long unassigned,
        long withPostmortem,
        long resolvedWithoutPostmortem) {
}
