import java.util.concurrent.Semaphore;

public class Biblioteca {

    private int cazadoresPuerta; // Cazadores esperando a que se forme el grupo en la puerta
    private boolean grupoCazadores; // Los 3 cazadores están listos
    private int cazadoresSaliendo; // Cazadores que han salido con los libros
    private int librosDisponibles;
    private int rondasRestantes; // Lleva la cuenta de rondas que le quedan a los cazadores (repiten el proceso 3
                                 // veces)
    private int magosEsperandoLibro; // Magos que estan esperando para pedir un libro en ese momento
    private int magosRestantes; // Magos que quedan por pasar a la biblioteca antes de que el bibliotecario
                                // termine su trabajo.

    private final Semaphore mutex = new Semaphore(1); // Un solo hilo puede entrar a la parte del código
    private final Semaphore esperarGrupoCazadores = new Semaphore(0); // Los cazadores esperan para entrar los tres
                                                                      // juntos
    private final Semaphore libroDisponibleMago = new Semaphore(0); // El mago epera hasta que tenga un libro disponible
    private final Semaphore esperarProcesamiento = new Semaphore(0); // Los cazadores esperan a que el bibliotecario
                                                                     // procese los libros
    private final Semaphore trabajoBibliotecario = new Semaphore(0); // Despertar al bibliotecario cuando hay trabajo

    public Biblioteca() {

        this.librosDisponibles = Constantes.N_BOOKS_LIBRARY; // Empieza con los libros que haya en la biblioteca
        this.rondasRestantes = Constantes.NUMBER_OF_HUNTS; // Empezamos con rondasRestantes = 3
        this.magosRestantes = Constantes.TOTAL_WIZARDS; // Para saber los magos que quedan.
    }

    public void llegaCazador(String nombreCazador) throws InterruptedException {

        mutex.acquire();
        cazadoresPuerta++;

        System.out.println("Cazador: " + nombreCazador
                + " ha llegado cargado de libros. Número de cazadores que han llegado: " + cazadoresPuerta);

        if (cazadoresPuerta == 3) {
            grupoCazadores = true;
            cazadoresSaliendo = 3;

            System.out.println(nombreCazador + ". Todos los cazadores han llegado. Se crea grupo");

            mutex.release();
            esperarGrupoCazadores.release(2); // Despertamos a dos cazadores que estaban esperando
            trabajoBibliotecario.release(); // Le despierto porque ya salen los cazadores

        } else {

            mutex.release();
            esperarGrupoCazadores.acquire(); // No despertamos todavía a los cazadores
        }

        esperarProcesamiento.acquire(); // Esperamos a que el bibliotecario procese los libros
        mutex.acquire();
        cazadoresSaliendo--;

        System.out.println(
                "Cazador: " + nombreCazador + " se marcha. Número de cazadores restantes: " + cazadoresSaliendo + "/3");

        if (cazadoresSaliendo == 0) {
            cazadoresPuerta = 0;
            grupoCazadores = false;
        }

        mutex.release();
    }

    public void procesarLibros() throws InterruptedException {

        mutex.acquire();
        int librosCazadores = Constantes.BOOKS_PER_HUNT * Constantes.NUM_HUNTERS; // Los libros que traen los cazadores
                                                                                  // en una ronda
        int hueco = Constantes.MAX_BOOKS_LIBRARY - librosDisponibles;

        if (hueco >= librosCazadores) { // Vemos si los libros que traen los cazadores caben o no en la biblioteca
            librosDisponibles += librosCazadores; // Si caben todos, se los sumamos a los libros actuales en la
                                                  // biblioteca
        } else {
            librosDisponibles += hueco; // Si no caben todos, sumamos el número que quepan
        }

        rondasRestantes--;
        grupoCazadores = false; //Todavía no está el grupo lleno

        System.out.println("BIBLIOTECARIO Libros procesados. Libros disponibles: " + librosDisponibles
                + " .Rondas restantes: " + rondasRestantes);

        mutex.release();
        esperarProcesamiento.release(Constantes.NUM_HUNTERS); // Despertamos a los cazadores, que estaban esperando a
                                                              // que se proesasen los libros
    }

    public void pedirLibro(int id) throws InterruptedException {

        mutex.acquire();
        magosEsperandoLibro++; // Llega un mago que quiere pedir un libro
        System.out.println("Mago: " + id + " ha pedido un libro prestado");
        trabajoBibliotecario.release(); // Despertamos al bibliotecario porque ha llegado alguien
        mutex.release();

        libroDisponibleMago.acquire(); // Los magos esperan a que esté disponible el libro

        System.out.println("Mago: " + id + " ha obtenido un libro");

    }

    public void darLibro() throws InterruptedException {
        mutex.acquire();

        if (magosEsperandoLibro > 0 && librosDisponibles > 0) {
            magosEsperandoLibro--;
            librosDisponibles--;

            System.out.println("El Bibliotecario ha dejado un libro. Quedan: " + librosDisponibles);
            mutex.release();
            libroDisponibleMago.release();
        } else {
            mutex.release();
        }

    }

    public void esperarTrabajo() throws InterruptedException {
        trabajoBibliotecario.acquire(); // Espera a que alguien le despierte
    }

    public boolean hayCazadoresListos() {
        return grupoCazadores; // Solo ve si están los 3 cazadores listos
    }

    public void magoAtendido() throws InterruptedException {
        mutex.acquire();
        magosRestantes--;
        mutex.release();
    }

    public boolean haTerminado() {
        return rondasRestantes == 0 && magosRestantes == 0;
    }

    public void despertarBibliotecario() {
        trabajoBibliotecario.release();
    }

}