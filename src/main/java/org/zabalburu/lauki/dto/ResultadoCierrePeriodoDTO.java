package org.zabalburu.lauki.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoCierrePeriodoDTO {
	private int totalProcesados;
	private int promocionados;
	private int repetidores;
	private int cambioCiclo;
	private int desactivados;
	private int eliminados;
	private int retosFinalizados;
	private int gruposPurgados;
	private int retosPurgados;
	private String cursoSuperiorCreado;
}
