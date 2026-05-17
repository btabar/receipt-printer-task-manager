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

    public List<PrintCommand> getCommands() {
        return commands;
    }

    public TicketBuilder(EscPos escpos) {
        this.escpos = escpos;
    }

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

    private enum StyleFlag {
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

            @Override
            protected void registerCodes() {
                for (Urgency level : Urgency.values()) {
                    StyleFlag.CODE_MAP.put(level.code, this);
                }
            }
        },
        DIFFICULTY(1) {
            @Override
            public void apply(EscPos escpos, List<PrintCommand> commands, String code) throws IOException {
                Style style = new Style();
                Difficulty level = Difficulty.fromCode(code);
                commands.add (() -> escpos.setStyle(style));
                commands.add(() -> escpos.writeLF(level.name()));
                commands.add(() -> escpos.feed(2));
            }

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

        static {
            for (StyleFlag flag : values()) {
                flag.registerCodes();
            }
        }

        // Lookup by code
        public static StyleFlag fromCode(String code) {
            StyleFlag flag = CODE_MAP.get(code);
            if (flag == null)  throw new IllegalArgumentException("Unknown code: " + code);

            return flag;
        }

        public abstract void apply(EscPos escpos, List<PrintCommand> commands, String code) throws IOException;
        protected abstract void registerCodes();
    }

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

        // Lookup by code
        public static Urgency fromCode(String code) {
            Urgency level = CODE_MAP.get(code);
            if (level == null)  throw new IllegalArgumentException("Unknown code: " + code);

            return level;
        }
    }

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

        // Lookup by code
        public static Difficulty fromCode(String code) {
            Difficulty level = CODE_MAP.get(code);
            if (level == null)  throw new IllegalArgumentException("Unknown code: " + code);

            return level;
        }
    }
}
