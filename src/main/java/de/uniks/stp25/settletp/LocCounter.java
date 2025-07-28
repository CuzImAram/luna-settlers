package de.uniks.stp25.settletp;


import java.io.*;
public class LocCounter {
    private static final String FILE_PATH = ""; //insert the path to your Java file here

    public static void main(String[] args) throws IOException {
        String filePath = args.length > 0 ? args[0] : FILE_PATH;
        BufferedReader in = new BufferedReader(new FileReader(filePath));
        String line;
        boolean inBlock = false;
        int count = 0;
        while ((line = in.readLine()) != null) {
            String t = line.trim();
            if (inBlock) {
                if (t.contains("*/")) {
                    inBlock = false;
                    t = t.substring(t.indexOf("*/") + 2).trim();
                    if (t.isEmpty()) continue;
                } else {
                    continue;
                }
            }
            if (t.startsWith("/*")) {
                inBlock = true;
                if (t.endsWith("*/") && t.length() > 4) {
                    inBlock = false; // /* … */ in one line
                    String rest = t.substring(t.indexOf("*/")+2).trim();
                    if (rest.isEmpty()) continue;
                } else {
                    continue;
                }
            }
            if (t.isEmpty() || t.startsWith("//")) continue;
            count++;
        }
        in.close();
        System.out.println("LOC: " + count);
        System.out.println("LOC: " + count);
        System.out.println("LOC: " + count);
        System.out.println("LOC: " + count);
        System.out.println("LOC: " + count);
        System.out.println("LOC: " + count);
        System.out.println("LOC: " + count);
        System.out.println("LOC: " + count);
        System.out.println("LOC: " + count);
        System.out.println("LOC: " + count);
        System.out.println("LOC: " + count);
        System.out.println("LOC: " + count);
        System.out.println("LOC: " + count);
        System.out.println("LOC: " + count);
    }
}
