package DistribuidoraAmaral.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Un producto dentro del carrito de compras (HU 13).
 * No es una tabla: vive en la sesión del cliente mientras arma su pedido.
 *
 * @author Tiffany Porras
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Item implements Serializable {

    private static final long serialVersionUID = 1L;

    // Referencia al producto (ya cargado de la base de datos)
    private Producto producto;

    // Cantidad que desea el cliente
    private int cantidad;

    // Precio del producto en el momento en que se agregó al carrito
    private BigDecimal precioHistorico;

    // Subtotal de esta línea: precio x cantidad
    public BigDecimal getSubTotal() {
        return precioHistorico.multiply(new BigDecimal(cantidad));
    }
}
