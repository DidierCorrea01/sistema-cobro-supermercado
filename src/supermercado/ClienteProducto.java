package supermercado;

import java.util.Collections;
import java.util.List;

public class ClienteProducto {

    private final String         nombreCliente;
    private final List<Producto> productos;

    public ClienteProducto(String nombreCliente, List<Producto> productos) {
        this.nombreCliente = nombreCliente;
        this.productos     = Collections.unmodifiableList(productos);
    }

    public String         getNombreCliente() { return nombreCliente; }
    public List<Producto> getProductos()     { return productos; }

    public double getCostoTotal() {
        return productos.stream().mapToDouble(Producto::getPrecio).sum();
    }

    public int getTiempoTotalProcesamiento() {
        return productos.stream().mapToInt(Producto::getTiempoProcesamiento).sum();
    }
}