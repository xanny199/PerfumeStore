package sk.upjs.perfumestore.app;

import java.util.TimeZone;

public class IDELauncher {
    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        PerfumeStoreApp.main(args);
    }
}
