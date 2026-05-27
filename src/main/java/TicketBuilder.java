import com.github.anastaciocintra.escpos.EscPos;
import com.github.anastaciocintra.escpos.EscPosConst;
import com.github.anastaciocintra.escpos.Style;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.apache.commons.text.WordUtils;

public class TicketBuilder implements PrintCommand{
    private List<PrintCommand> commands = new ArrayList<>();

    private final EscPos escpos;

    // Returns the list of queued print commands
    public List<PrintCommand> getCommands() {
        return commands;
    }

    public TicketBuilder(EscPos escpos) {
        this.escpos = escpos;
    }

    // Parses the style string into flags, applies each flag's ESC/POS commands, then appends the message and timestamp
    public void buildTicket (String style, String message, String dueDate) throws IOException {
        this.commands = new ArrayList<>();

        String[] codeArray = style.split("");

        List<Map.Entry<StyleFlag, String>> flagEntries = new ArrayList<>();
        for (String code : codeArray) {
            flagEntries.add(Map.entry(StyleFlag.fromCode(code), code));
        }

        flagEntries.sort(Comparator.comparingInt(e -> e.getKey().order));

        for (Map.Entry<StyleFlag, String> entry : flagEntries) {
            entry.getKey().apply(escpos, commands, entry.getValue());
            this.commands.add(() -> escpos.setStyle(new Style())); // reset style
        }

        this.commands.add(() -> escpos.writeLF(WordUtils.wrap(message, 48)));
        this.commands.add(() -> escpos.feed(5));
        addTimestamp();
        this.commands.add(escpos::close);
    }

    // Appends a right-aligned timestamp and cuts the paper at the end of the ticket
    private void addTimestamp() throws IOException {
        LocalDateTime currentTime = LocalDateTime.now();
        DateTimeFormatter formatedTime = DateTimeFormatter.ofPattern("MM-dd-yyyy hh:mm:ss a");
        String stringTime = currentTime.format(formatedTime);
        Style rightAlign = new Style().setJustification((EscPosConst.Justification.Right));
        this.commands.add(() -> escpos.setStyle((rightAlign)));
        this.commands.add(() -> escpos.writeLF(stringTime));
        this.commands.add(() -> escpos.feed(4).cut(EscPos.CutMode.FULL));
    }

    // Runs all queued print commands sequentially
    @Override
    public void execute() throws IOException {
        for (PrintCommand command : commands) {
            command.execute();
        }
    }

    // Top-level style categories; each maps a group of single-char codes to an ESC/POS command block.
    // The order field controls execution priority — lower order runs first regardless of input order.
    private enum StyleFlag {
        // Handles urgency-level codes (u, h, n, l) — prints the level name in large inverted text
        URGENCY(0) {
            @Override
            public void apply(EscPos escpos, List<PrintCommand> commands, String code) throws IOException {
                Style style = new Style();
                Urgency level = Urgency.fromCode(code);
                style.setColorMode(Style.ColorMode.WhiteOnBlack);
                style.setFontSize(Style.FontSize._3, Style.FontSize._3);
                commands.add (() -> escpos.setStyle(style));
                commands.add(() -> escpos.writeLF(level.name()));
                commands.add(() -> escpos.feed(2));
            }

            // Registers all Urgency codes into the shared CODE_MAP pointing to this flag
            @Override
            protected void registerCodes() {
                for (Urgency level : Urgency.values()) {
                    StyleFlag.CODE_MAP.put(level.code, this);
                }
            }
        },
        // Handles difficulty-level codes (c, d, s, e, k) — prints the level name in default style
        DIFFICULTY(1) {
            @Override
            public void apply(EscPos escpos, List<PrintCommand> commands, String code) throws IOException {
                Style style = new Style();
                Difficulty level = Difficulty.fromCode(code);
                commands.add (() -> escpos.setStyle(style));
                commands.add(() -> escpos.writeLF(level.name()));
                commands.add(() -> escpos.feed(2));
            }

            // Registers all Difficulty codes into the shared CODE_MAP pointing to this flag
            @Override
            protected void registerCodes() {
                for (Difficulty level : Difficulty.values()) {
                    StyleFlag.CODE_MAP.put(level.code, this);
                }
            }
        };

        private final int order;
        private static final Map<String, StyleFlag> CODE_MAP = new HashMap<>();

        StyleFlag(int order) {
            this.order = order;
        }

        // Populates CODE_MAP at class load time by calling registerCodes() on each constant
        static {
            for (StyleFlag flag : values()) {
                flag.registerCodes();
            }
        }

        // Returns the StyleFlag for the given code string, or throws if unrecognized
        public static StyleFlag fromCode(String code) {
            StyleFlag flag = CODE_MAP.get(code);
            if (flag == null)  throw new IllegalArgumentException("Unknown code: " + code);

            return flag;
        }

        // Adds ESC/POS commands for this flag's style to the command list
        public abstract void apply(EscPos escpos, List<PrintCommand> commands, String code) throws IOException;

        // Registers this flag's supported codes into the shared CODE_MAP
        protected abstract void registerCodes();
    }

    // Urgency levels and their single-char input codes
    private enum Urgency {
        URGENT("u"),
        HIGH("h"),
        NORMAL("n"),
        LOW("l");

        private final String code;
        private static final Map<String, Urgency> CODE_MAP;

        Urgency(String code) {
            this.code = code;
        }

        static {
            CODE_MAP = new HashMap<>();
            for (Urgency level : values()) {
                CODE_MAP.put(level.code, level);
            }
        }

        // Returns the Urgency level for the given code string, or throws if unrecognized
        public static Urgency fromCode(String code) {
            Urgency level = CODE_MAP.get(code);
            if (level == null)  throw new IllegalArgumentException("Unknown code: " + code);

            return level;
        }
    }

    // Difficulty levels and their single-char input codes
    private enum Difficulty {
        COMPLEX("c"),
        DIFFICULT("d"),
        STANDARD("s"),
        EASY("e"),
        UNKNOWN("k");

        private final String code;
        private static final Map<String, Difficulty> CODE_MAP;

        Difficulty(String code) {
            this.code = code;
        }

        static {
            CODE_MAP = new HashMap<>();
            for (Difficulty level : values()) {
                CODE_MAP.put(level.code, level);
            }
        }

        // Returns the Difficulty level for the given code string, or throws if unrecognized
        public static Difficulty fromCode(String code) {
            Difficulty level = CODE_MAP.get(code);
            if (level == null)  throw new IllegalArgumentException("Unknown code: " + code);

            return level;
        }
    }
}
