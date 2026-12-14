public class Bibliotecario extends Thread {

    private Biblioteca biblioteca;

    public Bibliotecario(Biblioteca biblioteca) {
        this.biblioteca = biblioteca;
    }

    public void run() {

        try {
            while(!biblioteca.haTerminado()){
                biblioteca.esperarTrabajo(); //Espera hasta que le despierten

                if(biblioteca.hayCazadoresListos()){  //Si son los cazadores los que le han despertado, procesa libros
                    biblioteca.procesarLibros();
                } else {
                    biblioteca.darLibro();  //Si son los magos los que le han despertado, les da libros
                }  
            } 
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

}