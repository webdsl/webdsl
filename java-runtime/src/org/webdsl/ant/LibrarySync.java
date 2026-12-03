package org.webdsl.ant;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.FileVisitResult;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class LibrarySync {
    private LibrarySync() {}

    public static void main(String[] args) throws Exception {
        Set<String> expected = new TreeSet<String>();
        Path destination;
        if (args.length == 2 && "legacy".equals(args[0])) {
            destination = Paths.get(args[1]);
        } else if (args.length == 3 && "install".equals(args[0])) {
            destination = Paths.get(args[1]);
            expected.addAll(jars(Paths.get(args[2]), false));
        } else if (args.length == 5 && "application".equals(args[0])) {
            destination = Paths.get(args[1]);
            expected.addAll(jars(Paths.get(args[2]), false));
            expected.addAll(jars(Paths.get(args[3]), false));
            expected.addAll(projectJars(Paths.get(args[4])));
        } else {
            throw new IllegalArgumentException("Invalid library cleanup arguments");
        }

        Files.createDirectories(destination);
        Set<String> obsolete = jars(destination, "application".equals(args[0]));
        obsolete.removeAll(expected);
        if (obsolete.isEmpty() || !confirm(destination, obsolete)) {
            return;
        }
        for (String name : obsolete) {
            Path file = destination.resolve(name);
            Files.delete(file);
            System.out.println("Removed outdated library " + file);
        }
    }

    private static Set<String> jars(final Path directory) throws IOException {
        return jars(directory, true, true);
    }

    private static Set<String> jars(final Path directory, boolean recursive) throws IOException {
        return jars(directory, recursive, false);
    }

    private static Set<String> jars(final Path directory, boolean recursive, boolean followLinks) throws IOException {
        final Set<String> result = new TreeSet<String>();
        if (!Files.isDirectory(directory)) {
            throw new IOException("Library directory does not exist: " + directory);
        }
        Files.walkFileTree(directory, followLinks ? EnumSet.of(FileVisitOption.FOLLOW_LINKS)
                        : EnumSet.noneOf(FileVisitOption.class),
                recursive ? Integer.MAX_VALUE : 1, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (Files.isRegularFile(file) && file.getFileName().toString().endsWith(".jar")) {
                    result.add(directory.relativize(file).toString());
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return result;
    }

    private static Set<String> projectJars(final Path project) throws IOException {
        final Set<String> result = new TreeSet<String>();
        final Set<String> excluded = new HashSet<String>(Arrays.asList(
                "WebContent", ".servletapp", "images", "stylesheets", "search", "html"));
        Files.walkFileTree(project, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attrs) throws IOException {
                if (!directory.equals(project)) {
                    String name = directory.getFileName().toString();
                    if (excluded.contains(name) || Files.isHidden(directory)) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    if ("lib".equals(name)) {
                        result.addAll(jars(directory));
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if (file.getFileName().toString().equals("lib") && Files.isDirectory(file)
                        && !Files.isHidden(file)) {
                    result.addAll(jars(file));
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return result;
    }

    private static boolean confirm(Path directory, Set<String> files)
            throws InterruptedException, ExecutionException {
        System.out.println("Outdated or unrecognized libraries in " + directory + ":");
        for (String file : files) {
            System.out.println("  " + file);
        }
        System.out.println("Remove these libraries? [Y/n] (default yes in 15 seconds): ");
        System.out.flush();
        ExecutorService input = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "library-cleanup-input");
            thread.setDaemon(true);
            return thread;
        });
        long start = System.nanoTime();
        try {
            String answer;
            try {
                answer = input.submit(() -> new BufferedReader(new InputStreamReader(System.in)).readLine())
                        .get(15, TimeUnit.SECONDS);
            } catch (TimeoutException e) {
                System.out.println("No response; removing libraries.");
                return true;
            }
            if (answer == null) {
                long remaining = TimeUnit.SECONDS.toNanos(15) - (System.nanoTime() - start);
                if (remaining > 0) {
                    TimeUnit.NANOSECONDS.sleep(remaining);
                }
                System.out.println("No response; removing libraries.");
                return true;
            }
            answer = answer.trim();
            boolean remove = answer.isEmpty() || answer.equalsIgnoreCase("y") || answer.equalsIgnoreCase("yes");
            if (!remove) {
                System.out.println("Keeping these libraries; they may cause classpath conflicts.");
            }
            return remove;
        } finally {
            input.shutdownNow();
        }
    }
}
