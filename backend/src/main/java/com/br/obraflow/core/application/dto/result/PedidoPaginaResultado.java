package com.br.obraflow.core.application.dto.result;


import java.util.List;

/**
 * Resultado da listagem paginada de pedidos.
 */
public record PedidoPaginaResultado(
        List<PedidoListaResultado> conteudo,
        int pagina,
        int tamanho,
        long totalElementos,
        int totalPaginas) {
}
