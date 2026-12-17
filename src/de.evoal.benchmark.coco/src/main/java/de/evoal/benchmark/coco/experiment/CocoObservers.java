package de.evoal.benchmark.coco.experiment;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The inputs of COCO's observer, checked before COCO's C code gets them. COCO fails (a
 *   {@code CocoException} of the binding) if it cannot create its data folder. It copies the options into buffers of
 *   fixed size without checking their length, it ends the process (a failed {@code assert}) if the
 *   options before the first double quote are too long, and it finds its option keys anywhere in the
 *   option string, also inside the values of other keys.
 */
final class CocoObservers {
    /**
     * The folder in the working folder into which COCO writes its data.
     */
    static final String DATA_FOLDER = "exdata";

    /**
     * The last suffix that COCO appends to an existing result folder ({@code -0001} to
     *   {@code -9998}). COCO fails if all of them exist.
     */
    private static final int LAST_SUFFIX = 9998;

    /**
     * COCO reads the algorithm description into a buffer of {@code 5 * COCO_PATH_MAX} bytes.
     *   {@code COCO_PATH_MAX} is 1024 on macOS and 4096 on Linux.
     */
    private static final int MAXIMUM_BYTES_OF_ALGORITHM_INFO = 5 * 1024 - 1;

    /**
     * COCO reads the algorithm name into a buffer of {@code COCO_PATH_MAX + 1} bytes.
     */
    private static final int MAXIMUM_BYTES_OF_ALGORITHM_NAME = 1023;

    /**
     * COCO copies the options before the first double quote with {@code coco_strdupf}, which ends the
     *   process if they have 220 characters or more. The experiment passes
     *   {@code result_folder: <folder> algorithm_name: "<name>" ...}, so the result folder has at
     *   most 219 - 32 characters (its characters take one byte each). As a folder name with COCO's
     *   suffix {@code -0001} to {@code -9998} it could have 250.
     */
    private static final int MAXIMUM_LENGTH_OF_RESULT_FOLDER = 187;

    /**
     * The keys of the options of COCO's observer ({@code coco_observer}) and of its bbob observer
     *   ({@code prefix}). COCO reads a key wherever it occurs in the option string, so the values
     *   must not contain them.
     */
    private static final List<String> OPTION_KEYS = List.of("algorithm_info", "algorithm_name",
                                                            "base_evaluation_triggers", "lin_target_precision",
                                                            "log_discrete_as_int", "log_target_precision",
                                                            "number_evaluation_triggers",
                                                            "number_target_triggers", "outer_folder", "precision_f",
                                                            "precision_g", "precision_x", "prefix", "result_folder",
                                                            "settings");

    /**
     * A result folder: a folder name of letters, digits, {@code .}, {@code _} and {@code -}.
     */
    private static final Pattern RESULT_FOLDER = Pattern.compile("[A-Za-z0-9._-]+");

    private CocoObservers() {
    }

    /**
     * @return The number of bytes of the value in the modified UTF-8 that JNI hands to COCO.
     */
    private static long byteLength(final String value) {
        long bytes = 0;
        for(int i = 0; i < value.length(); i++) {
            final char character = value.charAt(i);
            if(character != 0 && character < 0x80) {
                bytes += 1;
            } else if(character < 0x800) {
                bytes += 2;
            } else {
                bytes += 3;
            }
        }

        return bytes;
    }

    /**
     * Checks that COCO can create the result folder in its data folder: the data folder is a
     *   writable and searchable folder, or it does not exist and its parent is one. The result
     *   folder or one of the names that COCO tries after it ({@code -0001} to {@code -9998}) is
     *   free.
     *
     * @param dataFolder The data folder, {@value #DATA_FOLDER} in the working folder.
     * @param resultFolder The result folder, checked by
     *   {@link #checkOptions(String, String, String)}.
     * @throws IllegalStateException if COCO cannot create the result folder.
     */
    static void checkDataFolder(final Path dataFolder, final String resultFolder) {
        final Path absoluteFolder = dataFolder.toAbsolutePath();
        if(Files.isDirectory(absoluteFolder)) {
            final boolean isUsable = Files.isWritable(absoluteFolder) && Files.isExecutable(absoluteFolder);
            if(!isUsable) {
                throw new IllegalStateException("COCO's data folder " + absoluteFolder + " is not writable "
                                                + "and searchable.");
            }

            checkFreeResultFolder(absoluteFolder, resultFolder);

            return;
        }

        if(Files.exists(absoluteFolder, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("COCO's data folder " + absoluteFolder + " is not a folder.");
        }

        final Path parent = absoluteFolder.getParent();
        final boolean isParentUsable = Files.isWritable(parent) && Files.isExecutable(parent);
        if(!isParentUsable) {
            throw new IllegalStateException("COCO cannot create its data folder " + absoluteFolder + ", because the "
                                            + "folder " + parent + " is not writable and searchable.");
        }
    }

    /**
     * Checks that the result folder or one of the names that COCO tries after it is free.
     */
    private static void checkFreeResultFolder(final Path dataFolder, final String resultFolder) {
        final Path folder = dataFolder.resolve(resultFolder);
        if(!Files.exists(folder, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }

        for(int suffix = 1; suffix <= LAST_SUFFIX; suffix++) {
            final String name = String.format("%s-%04d", resultFolder, suffix);
            final Path nextFolder = dataFolder.resolve(name);
            if(!Files.exists(nextFolder, LinkOption.NOFOLLOW_LINKS)) {
                return;
            }
        }

        throw new IllegalStateException("COCO's data folder " + dataFolder + " has the result folders " + resultFolder
                                        + " and " + resultFolder + "-0001 to " + resultFolder + "-" + LAST_SUFFIX
                                        + ". Remove them or choose another result folder ("
                                        + CocoBlackboardEntries.RESULT_FOLDER + ").");
    }

    private static void checkKeys(final String parameter, final String value) {
        for(final String key : OPTION_KEYS) {
            if(value.contains(key)) {
                throw new IllegalArgumentException("The value (" + parameter + ") contains '" + key + "', a key of "
                                                   + "COCO's observer options, which COCO would read from it.");
            }
        }
    }

    /**
     * Checks the options of COCO's observer.
     *
     * @param resultFolder The result folder ({@code coco:result-folder}).
     * @param algorithmName The algorithm name ({@code coco:algorithm-name}).
     * @param algorithmInfo The algorithm description ({@code coco:algorithm-info}).
     * @throws IllegalArgumentException if the result folder is not a folder name of letters,
     *   digits, {@code .}, {@code _} and {@code -}, if the name or the description contains a
     *   double quote, a colon or a line break, if a value contains a key of COCO's observer options
     *   or if it is too long for COCO.
     */
    static void checkOptions(final String resultFolder, final String algorithmName, final String algorithmInfo) {
        final boolean isFolderName = RESULT_FOLDER.matcher(resultFolder).matches()
                                     && !".".equals(resultFolder)
                                     && !"..".equals(resultFolder);
        if(!isFolderName) {
            throw new IllegalArgumentException("The result folder '" + resultFolder + "' ("
                                               + CocoBlackboardEntries.RESULT_FOLDER + ") is not a folder name of "
                                               + "letters, digits, '.', '_' and '-' other than '.' and '..'.");
        }

        if(resultFolder.length() > MAXIMUM_LENGTH_OF_RESULT_FOLDER) {
            throw new IllegalArgumentException("The result folder (" + CocoBlackboardEntries.RESULT_FOLDER + ") has "
                                               + resultFolder.length() + " characters. COCO uses at most "
                                               + MAXIMUM_LENGTH_OF_RESULT_FOLDER + ".");
        }

        checkKeys(CocoBlackboardEntries.RESULT_FOLDER, resultFolder);
        checkText(CocoBlackboardEntries.ALGORITHM_NAME, algorithmName, MAXIMUM_BYTES_OF_ALGORITHM_NAME);
        checkText(CocoBlackboardEntries.ALGORITHM_INFO, algorithmInfo, MAXIMUM_BYTES_OF_ALGORITHM_INFO);
    }

    /**
     * Checks a value that COCO reads between double quotes: COCO would end it at a double quote,
     *   and a colon would make the word before it a key of the option string. COCO writes the name
     *   and the description into a line of its {@code .info} files each, so a line break would
     *   break the file for {@code cocopp}.
     */
    private static void checkText(final String parameter, final String value, final long maximumBytes) {
        final boolean hasDelimiter = value.contains("\"") || value.contains(":");
        if(hasDelimiter) {
            throw new IllegalArgumentException("The value (" + parameter + ") contains a double quote or a colon, "
                                               + "which COCO's option string does not allow.");
        }

        final boolean hasLineBreak = value.contains("\n") || value.contains("\r");
        if(hasLineBreak) {
            throw new IllegalArgumentException("The value (" + parameter + ") contains a line break, which would "
                                               + "break the line of COCO's data that holds it.");
        }

        checkKeys(parameter, value);

        final long bytes = byteLength(value);
        if(bytes > maximumBytes) {
            throw new IllegalArgumentException("The value (" + parameter + ") has " + bytes + " bytes in UTF-8. "
                                               + "COCO reads at most " + maximumBytes + ".");
        }
    }
}
