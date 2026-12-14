import java.util.concurrent.Semaphore;

public class Torre {

	private int ColaMagos; // Magos que hay en la cola
	private int magosAscensor; // Magos dentro del ascensor
	private int magosRestantes; // Magos que quedan por llegar a la cola
	private int tamañoGrupoMagos; // Variable para controlar la cantidad de magos en el viaje
	private boolean grupoListo; // Grupo completo para subir

	private int rafaga; // Para evitar inanición y que no se quede un tipo sin entrar en la torre.
	private int magosDentro; // Dentro de la torre.
	private int brujasDentro;
	private int magosEsperandoTorre; // Magos que quieren subir a la torre
	private int brujasEsperandoTorre; // Brujas que quieren subir a la torre
	private TipoTorre tipoTorre; // Para el enum.
	private int magosConPlaza; // Magos con permiso para entrar a la torre.
	private int brujasConPlaza;

	private final Semaphore mutex = new Semaphore(1); // Un solo hilo puede entrar a la parte del código
	private final Semaphore puedeEntrar = new Semaphore(0); // Gestiona magos dentro del ascensor, hay un máximo
	private final Semaphore puedeSalir = new Semaphore(0); // Gestiona magos en la torre
	private final Semaphore magoEntraAscensor = new Semaphore(0);
	private final Semaphore magoSaleAscensor = new Semaphore(0);
	private final Semaphore grupoMagos = new Semaphore(0); // Controla el grupo de magos para subir en el ascensor
	private final Semaphore esperarNuevoGrupo = new Semaphore(0); // Controla la espera para formar un nuevo grupo
	private final Semaphore esperaMagosTorre = new Semaphore(0); // Controla la espera por si los magos no pueden entrar
	private final Semaphore esperaBrujasTorre = new Semaphore(0); // Controla la espera por si las brujas no pueden
																	// entrar

	public enum TipoTorre {
		VACIA,
		MAGOS,
		BRUJAS
	}

	public Torre() {
		this.ColaMagos = ColaMagos;
		this.magosAscensor = magosAscensor;
		this.magosRestantes = Constantes.TOTAL_WIZARDS; // El número total de magos
		this.tamañoGrupoMagos = tamañoGrupoMagos;

		this.rafaga = rafaga;
		this.magosDentro = magosDentro;
		this.brujasDentro = brujasDentro;
		this.magosEsperandoTorre = magosEsperandoTorre;
		this.brujasEsperandoTorre = brujasEsperandoTorre;
		this.tipoTorre = TipoTorre.VACIA;
		this.magosConPlaza = magosConPlaza;
		this.brujasConPlaza = brujasConPlaza;
	}

	// Método al que llaman los magos desde su clase para subir
	public void subirAscensor(int id) throws InterruptedException {

		boolean magoPerteneceAlGrupo = false;
		System.out.println("Mago " + id + " quiere entrar a la Torre");

		while (!magoPerteneceAlGrupo) {

			mutex.acquire();

			if (!grupoListo) { // Si todavía no está el grupo listo

				// El mago llega a la cola del ascensor
				ColaMagos++;
				magosRestantes--;

				if (ColaMagos == Constantes.MAX_WIZARDS_ELEVATOR || magosRestantes == 0) {
					// Parte del if para cerrar el grupo (ascensor lleno)
					// Avisamos a Moist de que el grupo está lleno para que suba el ascensor
					tamañoGrupoMagos = ColaMagos;
					grupoListo = true;
					System.out.println(
							"Mago " + id + " es el que cierra el grupo del ascensor. Grupo creado. Tamaño del grupo: "
									+ tamañoGrupoMagos);
					magoPerteneceAlGrupo = true;
					grupoMagos.release(); // Despierta a Moist
				} else {
					// Parte del if para seguir añadiendo magos
					System.out.println("Mago" + id + " forma parte del grupo. Personas en el grupo: " + ColaMagos
							+ " .Número de magos restantes: " + magosRestantes);
					magoPerteneceAlGrupo = true;
				}
			}
			mutex.release();

			if (!magoPerteneceAlGrupo) {
				esperarNuevoGrupo.acquire();
			}
		}

		// Intenta ocupar una plaza en el ascensor, preguntando a Moist si puede entrar
		puedeEntrar.acquire();
		System.out.println("Mago " + id + " esperando por el ascensor");

		// Mago entra al ascensor
		mutex.acquire();
		ColaMagos--;
		magosAscensor++;
		// System.out.println("Mago " + id + " entra al ascensor");
		mutex.release();

		// Avisamos a Moist de que ha entrado alguien
		magoEntraAscensor.release();

		// Preguntamos a Moist si puede salir a la torre
		puedeSalir.acquire();

		magoEntraTorre(id);

		mutex.acquire();
		magosAscensor--;
		System.out.println(
				"Mago " + id + " ha salido del ascensor y está en la cima de la Torre. Yendo hacia la Biblioteca.");
		mutex.release();

		// Avisamos a Moist de que un mago ha salido del ascensor y ha llegado a la
		// torre
		magoSaleAscensor.release();

	}

	// Método al que va a llamar Moist para controlar el ascensor
	public void controlAscensor() throws InterruptedException {

		while (true) {

			System.out.println("******Moist está preparado para manejar el ascensor.");

			grupoMagos.acquire(); // Esperando a que se llene el ascensor de la capacidad máxima, lo gestiona el
									// método subirAscensor

			mutex.acquire();
			int viajeros = tamañoGrupoMagos;
			mutex.release();

			// Deja entrar al grupo entero, haciendo tantos release como viajeros haya
			for (int i = 0; i < viajeros; i++) {
				puedeEntrar.release();
			}

			// Moist espera a que entren todos los magos, cada mago que entra va haciendo
			// release en subirAscensor
			for (int i = 0; i < viajeros; i++) {
				magoEntraAscensor.acquire();
			}

			// Ascensor sube
			Thread.sleep(Constantes.ELEVATOR_TRIP_TIME);

			System.out.println("******Moist ha llegado arriba con el ascensor. Baja el ascensor ahora.");

			for (int i = 0; i < viajeros; i++) {
				puedeSalir.release();
			}

			for (int i = 0; i < viajeros; i++) {
				magoSaleAscensor.acquire();
			}

			mutex.acquire();
			tamañoGrupoMagos = 0;
			grupoListo = false;
			mutex.release();

			boolean terminarMoist;
			mutex.acquire();
			terminarMoist = (magosRestantes == 0 && ColaMagos == 0 && magosAscensor == 0);
			mutex.release();

			esperarNuevoGrupo.release(Constantes.TOTAL_WIZARDS);

			if (terminarMoist) {
				break;
			}

			// Ascensor baja
			Thread.sleep(Constantes.ELEVATOR_TRIP_TIME);
		}
	}

	public void magoEntraTorre(int id) throws InterruptedException {

		mutex.acquire();
		while (brujasDentro > 0 || (magosDentro + brujasDentro >= Constantes.MAX_PERSONS_TOWER)
				|| (tipoTorre == TipoTorre.MAGOS && rafaga >= Constantes.MAX_RAFAGA && brujasEsperandoTorre > 0)) {

			magosEsperandoTorre++;
			mutex.release();

			esperaMagosTorre.acquire();

			mutex.acquire();
			magosEsperandoTorre--;
		}

		if (magosConPlaza > 0) {
			magosConPlaza--;
		}

		magosDentro++;

		if (tipoTorre != TipoTorre.MAGOS) {
			tipoTorre = TipoTorre.MAGOS;
			rafaga = 1;
		} else {
			rafaga++;
		}

		System.out.println("Mago " + id + " entra en la torre. Magos dentro: " + magosDentro);

		if (magosConPlaza > 0) { // Si siguen quedando plazas para los Magos, despierto al siguiente
			esperaMagosTorre.release();
		}

		mutex.release();
	}

	public void brujaEntraTorre(int id) throws InterruptedException {

		mutex.acquire();
		while (magosDentro > 0
				|| (magosDentro + brujasDentro >= Constantes.MAX_PERSONS_TOWER)
				|| (tipoTorre == TipoTorre.BRUJAS && rafaga >= Constantes.MAX_RAFAGA && magosEsperandoTorre > 0)) {

			brujasEsperandoTorre++;
			mutex.release();

			esperaBrujasTorre.acquire();

			mutex.acquire();
			brujasEsperandoTorre--;
		}

		if (brujasConPlaza > 0) {
			brujasConPlaza--;
		}

		brujasDentro++;

		if (tipoTorre != TipoTorre.BRUJAS) {
			tipoTorre = TipoTorre.BRUJAS;
			rafaga = 1;
		} else {
			rafaga++;
		}

		System.out.println("Bruja " + id + " entra en la torre. Brujas dentro: " + brujasDentro);

		if (brujasConPlaza > 0) { // Si siguen quedando plazas, que entren más brujas
			esperaBrujasTorre.release();
		}

		mutex.release();
	}

	public void magoSaleTorre(int id) throws InterruptedException {

		mutex.acquire();

		magosDentro--;
		System.out.println("Mago " + id + " sale de la torre");

		if (magosDentro == 0) {
			tipoTorre = TipoTorre.VACIA;
			rafaga = 0;
			magosConPlaza = 0;
			brujasConPlaza = 0;

			if (brujasEsperandoTorre > 0) {
				tipoTorre = TipoTorre.BRUJAS;
				brujasConPlaza = brujasEsperandoTorre;
				esperaBrujasTorre.release();

			} else if (magosEsperandoTorre > 0) {
				tipoTorre = TipoTorre.MAGOS;
				magosConPlaza = magosEsperandoTorre;
				esperaMagosTorre.release();
			}
		}
		mutex.release();
	}

	public void brujaSaleTorre(int id) throws InterruptedException {

		mutex.acquire();

		brujasDentro--;
		System.out.println("Bruja " + id + " sale de la torre");

		if (brujasDentro == 0) {
			tipoTorre = TipoTorre.VACIA;
			rafaga = 0;
			magosConPlaza = 0;
			brujasConPlaza = 0;

			if (magosEsperandoTorre > 0) {
				tipoTorre = TipoTorre.MAGOS;
				magosConPlaza = magosEsperandoTorre;
				esperaMagosTorre.release();
			} else if (brujasEsperandoTorre > 0) {
				tipoTorre = TipoTorre.BRUJAS;
				brujasConPlaza = brujasEsperandoTorre;
				esperaBrujasTorre.release();
			}

		}
		mutex.release();

	}
}
