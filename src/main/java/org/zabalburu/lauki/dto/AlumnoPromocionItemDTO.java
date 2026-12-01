package org.zabalburu.lauki.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AlumnoPromocionItemDTO {
	private Integer usuarioId;
	private String accion;
	private Integer cursoDestinoId;
}
