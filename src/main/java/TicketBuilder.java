import com.github.anastaciocintra.escpos.EscPos;
import com.github.anastaciocintra.escpos.EscPosConst;
import com.github.anastaciocintra.escpos.Style;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class TicketBuilder implements PrintCommand{
    private List<PrintCommand> commands;

    private final EscPos escpos;

    public List<PrintCommand> getCommands() {
        return commands;
    }

    public TicketBuilder(EscPos escpos) {
        this.escpos = escpos;
    }

    private enum StyleFlag {
        URGENT("u") {

            public void apply() {

            }
        },
        HIGH("h") {
            @Override
            public void apply() {

            }
        };

        StyleFlag(String code) {}

        // Lookup by code
        public static StyleFlag fromCode(String code) {

        }

        public abstract void apply();
    }

    public void buildTicket (String style, String message) throws IOException {
        this.commands = new ArrayList<>();

        this.commands.add(() -> escpos.writeLF("TODO NEXT: allow for user input"));
        this.commands.add(() -> escpos.feed(5));
        addTimestamp();
        this.commands.add(escpos::close);
    }

    private void addTimestamp() throws IOException {
        LocalDateTime currentTime = LocalDateTime.now();
        DateTimeFormatter formatedTime = DateTimeFormatter.ofPattern("MM-dd-yyyy hh:mm:ss a");
        String stringTime = currentTime.format(formatedTime);
        Style rightAlign = new Style().setJustification((EscPosConst.Justification.Right));
        this.commands.add(() -> escpos.setStyle((rightAlign)));
        this.commands.add(() -> escpos.writeLF(stringTime));
        this.commands.add(() -> escpos.feed(4).cut(EscPos.CutMode.FULL));
    }

    @Override
    public void execute() throws IOException {
        for (PrintCommand command : commands) {
            command.execute();
        }
    }
}
