package ch.bbw.exceptions;

/**
 * Wird geworfen, wenn eine Kontonummer nicht existiert.
 *
 * Entscheid: Die Klasse erweitert bewusst InvalidAmountException.
 * Bank.getAccount(...) wirft bisher schon diese Exception, und die
 * bestehenden Tests erwarten sie. So bleibt alles kompatibel, und die
 * Web-Schicht kann trotzdem unterscheiden:
 * unbekannte Kontonummer = 404, ungültiger Betrag = 400.
 */
public class AccountNotFoundException extends InvalidAmountException {
    public AccountNotFoundException(String id) {
        super("Invalid bank id: " + id);
    }
}