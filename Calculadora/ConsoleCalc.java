import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Scanner;

/* ===================== ORIGINATOR (MEMENTO) ===================== */
class Calculator { // Originator / Receiver
    private double value = 0.0;

    public double getValue() { return value; }
    public void setValue(double v) { value = v; }

    public Memento save() { return new Memento(value); }
    public void restore(Memento m) { this.value = m.state; }

    public static final class Memento {
        private final double state;
        private Memento(double state) { this.state = state; }
    }
}

/* ===================== COMMAND (INTERFAZ & BASE) ===================== */
interface Command {
    void execute();
    void undo();
    String label();
    Instant timestamp();
}

abstract class BaseCommand implements Command {
    protected final Calculator calc;
    private Calculator.Memento backup;
    private final String lbl;
    private final Instant ts;

    protected BaseCommand(Calculator calc, String label) {
        this.calc = calc;
        this.lbl = label;
        this.ts  = Instant.now();
    }

    protected final void saveBackup() { backup = calc.save(); }
    @Override public void undo() { if (backup != null) calc.restore(backup); }
    @Override public String label() { return lbl; }
    @Override public Instant timestamp() { return ts; }
}

class AddCommand extends BaseCommand {
    private final double operand;
    public AddCommand(Calculator c, double op) { super(c, "+ " + op); this.operand = op; }
    @Override public void execute() { saveBackup(); calc.setValue(calc.getValue() + operand); }
}
class SubCommand extends BaseCommand {
    private final double operand;
    public SubCommand(Calculator c, double op) { super(c, "- " + op); this.operand = op; }
    @Override public void execute() { saveBackup(); calc.setValue(calc.getValue() - operand); }
}
class MulCommand extends BaseCommand {
    private final double operand;
    public MulCommand(Calculator c, double op) { super(c, "× " + op); this.operand = op; }
    @Override public void execute() { saveBackup(); calc.setValue(calc.getValue() * operand); }
}
class DivCommand extends BaseCommand {
    private final double operand;
    public DivCommand(Calculator c, double op) { super(c, "÷ " + op); this.operand = op; }
    @Override public void execute() {
        if (operand == 0.0) throw new ArithmeticException("División por cero");
        saveBackup(); calc.setValue(calc.getValue() / operand);
    }
}
class ClearCommand extends BaseCommand {
    public ClearCommand(Calculator c) { super(c, "clear"); }
    @Override public void execute() { saveBackup(); calc.setValue(0.0); }
}

/* ===================== CARETAKER + INVOKER (HISTORIAL) ===================== */
class History {
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    public void run(Command c) {
        c.execute();
        undoStack.push(c);
        redoStack.clear();
    }
    public boolean canUndo() { return !undoStack.isEmpty(); }
    public boolean canRedo() { return !redoStack.isEmpty(); }

    public void undo() {
        if (!canUndo()) return;
        Command c = undoStack.pop();
        c.undo();
        redoStack.push(c);
    }
    public void redo() {
        if (!canRedo()) return;
        Command c = redoStack.pop();
        c.execute();
        undoStack.push(c);
    }

    public String prettyUndoStack() {
        StringBuilder sb = new StringBuilder();
        for (Command c : undoStack) {
            sb.append("• ").append(c.label())
              .append(" @ ").append(c.timestamp())
              .append("\n");
        }
        return sb.toString();
    }
}

/* ===================== CONSOLA / REPL ===================== */
public class ConsoleCalc {
    public static void main(String[] args) {
        Calculator calc = new Calculator();
        History hist = new History();
        Scanner sc = new Scanner(System.in);

        System.out.println("Calc (Command + Memento) — escribe 'help' para ver comandos.\n");

        boolean running = true;
        while (running) {
            System.out.print("> ");
            String line = sc.nextLine().trim();
            if (line.isEmpty()) continue;

            try {
                switch (firstWord(line).toLowerCase()) {
                    case "help":
                        printHelp();
                        break;
                    case "val":
                        System.out.println("Valor = " + calc.getValue());
                        break;
                    case "hist":
                        String h = hist.prettyUndoStack();
                        System.out.print(h.isEmpty() ? "(historial vacío)\n" : h);
                        break;
                    case "undo":
                        if (!hist.canUndo()) { System.out.println("Nada que deshacer."); break; }
                        hist.undo();
                        System.out.println("Deshecho. Valor = " + calc.getValue());
                        break;
                    case "redo":
                        if (!hist.canRedo()) { System.out.println("Nada que rehacer."); break; }
                        hist.redo();
                        System.out.println("Rehecho. Valor = " + calc.getValue());
                        break;
                    case "clear":
                        hist.run(new ClearCommand(calc));
                        System.out.println("Clear. Valor = " + calc.getValue());
                        break;
                    case "+":
                    case "add":
                        hist.run(new AddCommand(calc, parseOperand(line)));
                        System.out.println("OK. Valor = " + calc.getValue());
                        break;
                    case "-":
                    case "sub":
                        hist.run(new SubCommand(calc, parseOperand(line)));
                        System.out.println("OK. Valor = " + calc.getValue());
                        break;
                    case "*":
                    case "mul":
                        hist.run(new MulCommand(calc, parseOperand(line)));
                        System.out.println("OK. Valor = " + calc.getValue());
                        break;
                    case "/":
                    case "div":
                        hist.run(new DivCommand(calc, parseOperand(line)));
                        System.out.println("OK. Valor = " + calc.getValue());
                        break;
                    case "exit":
                    case "quit":
                        running = false;
                        break;
                    default:
                        System.out.println("Comando no reconocido. Escribe 'help'.");
                }
            } catch (ArithmeticException ae) {
                System.out.println("Error: " + ae.getMessage());
            } catch (Exception e) {
                System.out.println("Error de entrada. Uso: '+ 5', '* 3', '/ 2', 'clear', 'undo', 'redo', 'val'.");
            }
        }

        System.out.println("Bye!");
    }

    private static void printHelp() {
        System.out.println("Comandos:");
        System.out.println("  + n     | add n");
        System.out.println("  - n     | sub n");
        System.out.println("  * n     | mul n");
        System.out.println("  / n     | div n");
        System.out.println("  clear   | pone el valor en 0");
        System.out.println("  undo    | deshacer");
        System.out.println("  redo    | rehacer");
        System.out.println("  val     | mostrar valor actual");
        System.out.println("  hist    | mostrar historial (últimos primero)");
        System.out.println("  help    | ayuda");
        System.out.println("  exit    | salir");
    }

    private static String firstWord(String line) {
        int i = line.indexOf(' ');
        return (i < 0) ? line : line.substring(0, i);
    }

    private static double parseOperand(String line) {
        String[] parts = line.split("\\s+");
        if (parts.length < 2) throw new IllegalArgumentException("Falta operando.");
        return Double.parseDouble(parts[1]);
    }
}
