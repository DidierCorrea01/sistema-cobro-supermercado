package supermercado;

import java.util.concurrent.BlockingQueue;
import java.util.function.Consumer;

public class Cajera implements Runnable {

    private final String                         nombre;
    private final BlockingQueue<ClienteProducto> colaClientes;
    private final Consumer<String>               logCallback;

    private long tiempoTotalTrabajado = 0;
    private int  clientesAtendidos    = 0;

    public Cajera(String nombre,
                  BlockingQueue<ClienteProducto> colaClientes,
                  Consumer<String> logCallback) {
        this.nombre       = nombre;
        this.colaClientes = colaClientes;
        this.logCallback  = logCallback;
    }

    @Override
    public void run() {
        log("► " + nombre + " abrió su caja y está lista para atender.");
        ClienteProducto cliente;
        while ((cliente = colaClientes.poll()) != null) {
            procesarCliente(cliente);
        }
        log("✖ " + nombre + " cerró su caja. Atendió "
            + clientesAtendidos + " cliente(s) en "
            + tiempoTotalTrabajado + " ms.");
    }

    private void procesarCliente(ClienteProducto cliente) {
        log("↳ " + nombre + " cobrando a: " + cliente.getNombreCliente());
        long inicio = System.currentTimeMillis();

        for (Producto producto : cliente.getProductos()) {
            try {
                Thread.sleep(producto.getTiempoProcesamiento());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            log("    ✔ " + producto.getNombre()
                + "   $" + String.format("%,.0f", producto.getPrecio())
                + "   (" + producto.getTiempoProcesamiento() + " ms)");
        }

        long duracion = System.currentTimeMillis() - inicio;
        tiempoTotalTrabajado += duracion;
        clientesAtendidos++;

        log("  💰 " + cliente.getNombreCliente()
            + "  |  Total: $" + String.format("%,.0f", cliente.getCostoTotal())
            + "  |  Tiempo: " + duracion + " ms");
    }

    private void log(String msg) {
        if (logCallback != null) logCallback.accept(msg);
    }

    public String getNombre()               { return nombre; }
    public long   getTiempoTotalTrabajado() { return tiempoTotalTrabajado; }
    public int    getClientesAtendidos()    { return clientesAtendidos; }
}