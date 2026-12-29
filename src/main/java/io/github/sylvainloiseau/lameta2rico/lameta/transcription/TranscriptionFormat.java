package io.github.sylvainloiseau.lameta2rico.lameta.transcription;

/** The application or format of a transcription, with the name it has in the title of a record. */
public enum TranscriptionFormat {
    ELAN("Elan"),
    PRAAT("Praat"),
    FLEX("FLEx"),
    TRANSCRIBER("Transcriber"),
    CLAN("CLAN"),
    EXMARALDA("EXMARaLDA"),
    PANGLOSS("Pangloss"),
    TEI("TEI"),
    TOOLBOX("Toolbox"),
    JSON("JSON"),
    TSV("TSV"),
    SRT("SRT", true),
    WEBVTT("WebVTT", true),
    SBV("SBV", true),
    ASS("ASS", true),
    TTML("TTML", true),
    WORD("Word"),
    EXCEL("Excel"),
    OPEN_DOCUMENT("OpenDocument"),
    PDF("PDF"),
    RTF("RTF"),
    CSV("CSV"),
    PLAIN_TEXT("Plain text");

    private final String label;
    private final boolean isSubtitles;

    TranscriptionFormat(String label) {
        this(label, false);
    }

    TranscriptionFormat(String label, boolean isSubtitles) {
        this.label = label;
        this.isSubtitles = isSubtitles;
    }

    public String label() {
        return label;
    }

    /** Subtitles are a transcription or a translation. */
    public boolean isSubtitles() {
        return isSubtitles;
    }
}
