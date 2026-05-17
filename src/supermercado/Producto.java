package supermercado;

public class Producto {

    private String nombre;
    private double precio;
    private int    tiempoProcesamiento;

    public Producto(String nombre, double precio, int tiempoProcesamiento) {
        this.nombre              = nombre;
        this.precio              = precio;
        this.tiempoProcesamiento = tiempoProcesamiento;
    }

    public String getNombre()              { return nombre; }
    public double getPrecio()              { return precio; }
    public int    getTiempoProcesamiento() { return tiempoProcesamiento; }

    public void setNombre(String n)  { this.nombre = n; }
    public void setPrecio(double p)  { this.precio = p; }
    public void setTiempoProcesamiento(int t) { this.tiempoProcesamiento = t; }

    @Override
    public String toString() {
        return String.format("%-26s $%,.0f  (%d ms)", nombre, precio, tiempoProcesamiento);
    }
}