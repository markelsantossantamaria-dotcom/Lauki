package org.zabalburu.lauki.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import org.zabalburu.lauki.domain.enums.EstadoTarea;

public record TareaResponse(
		Integer id,
		String titulo,
		String descripcion,
		EstadoTarea estado,
		Integer faseId,
		String faseNombre,
		Integer faseOrden,
		Integer responsableId,
		String responsableInicial,
		LocalDateTime fechaCreacion,
		LocalDateTime fechaInicializacion,
		LocalDateTime fechaFinalizacionEsperada,
		LocalDateTime fechaFinalizacionReal,
		String ultimoMotivoBloqueo,
		long totalComentarios,
		List<LogTareaResponse> logs,
		String responsableFotoUrl,
		List<Integer> colaboradorIds
) {
	public TareaResponse(
			Integer id,
			String titulo,
			String descripcion,
			EstadoTarea estado,
			Integer faseId,
			String faseNombre,
			Integer faseOrden,
			Integer responsableId,
			String responsableInicial,
			LocalDateTime fechaCreacion,
			LocalDateTime fechaInicializacion,
			LocalDateTime fechaFinalizacionEsperada,
			LocalDateTime fechaFinalizacionReal,
			String ultimoMotivoBloqueo,
			long totalComentarios,
			List<LogTareaResponse> logs,
			String responsableFotoUrl) {
		this(id, titulo, descripcion, estado, faseId, faseNombre, faseOrden, responsableId, responsableInicial,
				fechaCreacion, fechaInicializacion, fechaFinalizacionEsperada, fechaFinalizacionReal,
				ultimoMotivoBloqueo, totalComentarios, logs, responsableFotoUrl, List.of());
	}

	public TareaResponse(
			Integer id,
			String titulo,
			String descripcion,
			EstadoTarea estado,
			Integer faseId,
			String faseNombre,
			Integer faseOrden,
			Integer responsableId,
			String responsableInicial,
			LocalDateTime fechaCreacion,
			LocalDateTime fechaInicializacion,
			LocalDateTime fechaFinalizacionEsperada,
			LocalDateTime fechaFinalizacionReal,
			String ultimoMotivoBloqueo,
			long totalComentarios,
			List<LogTareaResponse> logs) {
		this(id, titulo, descripcion, estado, faseId, faseNombre, faseOrden, responsableId, responsableInicial,
				fechaCreacion, fechaInicializacion, fechaFinalizacionEsperada, fechaFinalizacionReal,
				ultimoMotivoBloqueo, totalComentarios, logs, null, List.of());
	}
}
