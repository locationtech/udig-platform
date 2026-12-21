/**
 * uDig - User Friendly Desktop Internet GIS client
 * http://udig.refractions.net
 * (C) 2026, Refractions Research Inc.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.dev.emf;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.xml.parsers.DocumentBuilderFactory;

import org.eclipse.emf.codegen.ecore.generator.Generator;
import org.eclipse.emf.codegen.ecore.generator.GeneratorAdapterFactory;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.codegen.ecore.genmodel.GenModelPackage;
import org.eclipse.emf.codegen.ecore.genmodel.generator.GenBaseGeneratorAdapter;
import org.eclipse.emf.codegen.ecore.genmodel.generator.GenModelGeneratorAdapterFactory;
import org.eclipse.emf.common.util.BasicMonitor;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.plugin.EcorePlugin;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.impl.EcoreResourceFactoryImpl;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.core.ToolFactory;
import org.eclipse.jdt.core.dom.AST;
import org.eclipse.jdt.core.dom.ASTNode;
import org.eclipse.jdt.core.dom.ASTParser;
import org.eclipse.jdt.core.dom.ASTVisitor;
import org.eclipse.jdt.core.dom.Assignment;
import org.eclipse.jdt.core.dom.ClassInstanceCreation;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.dom.ParameterizedType;
import org.eclipse.jdt.core.dom.VariableDeclarationFragment;
import org.eclipse.jdt.core.formatter.CodeFormatter;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.IDocument;
import org.eclipse.text.edits.TextEdit;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Generates the model code of EMF genmodels without the Eclipse IDE and formats the generated Java
 * files with the uDig formatter profile.
 * <p>
 * The generator merges into the existing sources: code that is not marked {@code @generated} (or
 * marked {@code @generated NOT}) is kept. Java files that the generator changes or creates are
 * formatted. Other files the generator touches (e.g. {@code MANIFEST.MF}, {@code plugin.xml}) are
 * restored and only reported, because they are maintained by hand.
 * <p>
 * Arguments: {@code <udig-platform dir> <formatter profile xml> <genmodel>[,<genmodel>...]}, the
 * genmodels relative to the udig-platform directory.
 */
public class GenerateModelCode {

    private static final String JAVA_LEVEL = "17";

    private static final Pattern TRAILING_WHITESPACE = Pattern.compile("[ \\t]+(?=\\r?$)",
            Pattern.MULTILINE);

    private static final Pattern IMPORT = Pattern.compile(
            "(?m)^import\\s+([\\w.]+(?:\\.\\*)?|static\\s+[\\w.]+(?:\\.\\*)?)\\s*;[ \\t]*(?:\\r?\\n)?");

    private static final Pattern PACKAGE = Pattern.compile("(?m)^package\\s+([\\w.]+)\\s*;");

    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            System.err.println(
                    "usage: GenerateModelCode <udig-platform dir> <formatter profile> <genmodel>[,<genmodel>...]");
            System.exit(2);
        }
        Path root = Path.of(args[0]).toRealPath();
        CodeFormatter formatter = ToolFactory.createCodeFormatter(readProfile(Path.of(args[1])));

        initEmf(root);
        boolean ok = true;
        for (String genModel : args[2].split(",")) {
            ok &= generate(root, root.resolve(genModel.trim()).toRealPath(), formatter);
        }
        if (!ok) {
            System.exit(1);
        }
    }

    private static void initEmf(Path root) throws IOException {
        EcorePackage.eINSTANCE.eClass();
        GenModelPackage.eINSTANCE.eClass();
        Resource.Factory.Registry.INSTANCE.getExtensionToFactoryMap().put("*",
                new EcoreResourceFactoryImpl());
        GeneratorAdapterFactory.Descriptor.Registry.INSTANCE.addDescriptor(GenModelPackage.eNS_URI,
                GenModelGeneratorAdapterFactory.DESCRIPTOR);

        // platform:/resource/<bundle>/ -> plugins/<bundle>/
        try (Stream<Path> bundles = Files.list(root.resolve("plugins"))) {
            bundles.filter(Files::isDirectory)
                    .forEach(bundle -> EcorePlugin.getPlatformResourceMap()
                            .put(bundle.getFileName().toString(), URI.createFileURI(bundle + "/")));
        }
        // platform:/plugin/<bundle>/ of EMF (e.g. Ecore.genmodel) -> jar on the class path
        mapPlugin("org.eclipse.emf.ecore", EcorePackage.class);
        mapPlugin("org.eclipse.emf.codegen.ecore", GenModelPackage.class);
    }

    private static void mapPlugin(String bundle, Class<?> classInJar) {
        String jar = classInJar.getProtectionDomain().getCodeSource().getLocation().toString();
        URIConverter.URI_MAP.put(URI.createURI("platform:/plugin/" + bundle + "/"),
                URI.createURI("archive:" + jar + "!/"));
    }

    private static boolean generate(Path root, Path genModelFile, CodeFormatter formatter)
            throws IOException {
        Path bundle = genModelFile.getParent().getParent();
        System.out.println("Generating " + root.relativize(genModelFile));
        Map<Path, byte[]> before = snapshot(bundle);

        ResourceSet resourceSet = new ResourceSetImpl();
        resourceSet.getURIConverter().getURIMap().putAll(URIConverter.URI_MAP);
        URI uri = URI.createPlatformResourceURI(
                bundle.getFileName() + "/" + bundle.relativize(genModelFile), true);
        GenModel genModel = (GenModel) resourceSet.getResource(uri, true).getContents().get(0);
        genModel.reconcile();
        genModel.setCanGenerate(true);

        Generator generator = new Generator();
        generator.setInput(genModel);
        Diagnostic diagnostic = generator.generate(genModel,
                GenBaseGeneratorAdapter.MODEL_PROJECT_TYPE, new BasicMonitor());
        report(diagnostic);

        Map<Path, byte[]> after = snapshot(bundle);
        int changed = 0;
        for (Map.Entry<Path, byte[]> entry : after.entrySet()) {
            Path file = entry.getKey();
            byte[] old = before.get(file);
            if (Arrays.equals(old, entry.getValue())) {
                continue;
            }
            if (file.toString().endsWith(".java")) {
                String code = new String(entry.getValue(), StandardCharsets.UTF_8);
                code = cleanUpImports(code,
                        old == null ? "" : new String(old, StandardCharsets.UTF_8), file, root);
                code = useDiamond(code);
                byte[] formatted = format(formatter, file, code);
                Files.write(file, formatted);
                if (!Arrays.equals(old, formatted)) {
                    System.out.println("  changed: " + root.relativize(file));
                    changed++;
                }
            } else if (old != null) {
                Files.write(file, old);
                System.out.println(
                        "  kept, maintained by hand: " + root.relativize(file));
            } else {
                Files.delete(file);
                System.out
                        .println("  not created, maintained by hand: " + root.relativize(file));
            }
        }
        System.out.println("  " + changed + " Java files changed");
        return diagnostic.getSeverity() < Diagnostic.ERROR;
    }

    private static void report(Diagnostic diagnostic) {
        if (diagnostic.getSeverity() != Diagnostic.OK) {
            System.out.println("  " + diagnostic.getMessage());
            for (Diagnostic child : diagnostic.getChildren()) {
                System.out.println("    " + child.getMessage());
            }
        }
    }

    /** All files of the bundle except build output, with their content. */
    private static Map<Path, byte[]> snapshot(Path bundle) throws IOException {
        Map<Path, byte[]> files = new TreeMap<>();
        try (Stream<Path> paths = Files.walk(bundle)) {
            for (Path path : paths.filter(Files::isRegularFile)
                    .filter(p -> !bundle.relativize(p).startsWith("target")
                            && !bundle.relativize(p).startsWith("bin"))
                    .collect(Collectors.toList())) {
                files.put(path, Files.readAllBytes(path));
            }
        }
        return files;
    }

    /**
     * The generator adds imports for all types its templates use, also where the code is not
     * generated anymore, and on-demand imports like {@code import a.b.*;}. Removes the imports the
     * generator added that are unused and replaces its new on-demand imports of packages in the
     * bundle with single type imports. Imports that were in the file before stay as they are.
     */
    private static String cleanUpImports(String code, String old, Path file, Path root) {
        Matcher imports = IMPORT.matcher(code);
        List<String> previous = new ArrayList<>();
        for (Matcher m = IMPORT.matcher(old); m.find();) {
            previous.add(m.group(1));
        }
        int end = 0;
        while (imports.find()) {
            end = imports.end();
        }
        String body = code.substring(end);
        StringBuilder result = new StringBuilder();
        int last = 0;
        imports.reset();
        while (imports.find()) {
            String name = imports.group(1);
            if (previous.contains(name) || name.startsWith("static ")) {
                continue;
            }
            String replacement = imports.group();
            if (name.endsWith(".*")) {
                replacement = singleTypeImports(name, body, code, file);
            } else if (!isUsed(name.substring(name.lastIndexOf('.') + 1), body)) {
                replacement = "";
            }
            result.append(code, last, imports.start()).append(replacement);
            last = imports.end();
        }
        result.append(code.substring(last));
        return result.toString();
    }

    /** Single type imports for the types of the package (in the source folder) the body uses. */
    private static String singleTypeImports(String onDemand, String body, String code, Path file) {
        String packageName = onDemand.substring(0, onDemand.length() - 2);
        Path sourceFolder = file.getParent();
        Matcher packageMatcher = PACKAGE.matcher(code);
        if (packageMatcher.find()) {
            for (int i = packageMatcher.group(1).split("\\.").length; i > 0; i--) {
                sourceFolder = sourceFolder.getParent();
            }
        }
        Path packageFolder = sourceFolder.resolve(packageName.replace('.', '/'));
        if (!Files.isDirectory(packageFolder)) {
            System.out.println("  kept import " + onDemand + " in " + file.getFileName());
            return "import " + onDemand + ";";
        }
        StringBuilder imports = new StringBuilder();
        try (Stream<Path> types = Files.list(packageFolder)) {
            types.map(type -> type.getFileName().toString()).filter(type -> type.endsWith(".java"))
                    .map(type -> type.substring(0, type.length() - ".java".length())).sorted()
                    .filter(type -> isUsed(type, body)
                            && !code.contains("import " + packageName + "." + type + ";"))
                    .forEach(type -> imports.append("import ").append(packageName).append('.')
                            .append(type).append(";\n"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return imports.toString().trim();
    }

    private static boolean isUsed(String simpleName, String body) {
        return Pattern.compile("\\b" + Pattern.quote(simpleName) + "\\b").matcher(body).find();
    }

    /**
     * Uses the diamond operator where EMF writes the type arguments, e.g.
     * {@code entries = new EObjectContainmentEList<BlackboardEntry>(...)}: in assignments and
     * initializers of variables, not for anonymous classes.
     */
    private static String useDiamond(String code) {
        ASTParser parser = ASTParser.newParser(AST.getJLSLatest());
        parser.setKind(ASTParser.K_COMPILATION_UNIT);
        parser.setCompilerOptions(javaOptions(new HashMap<>()));
        parser.setSource(code.toCharArray());
        CompilationUnit unit = (CompilationUnit) parser.createAST(null);
        List<int[]> ranges = new ArrayList<>();
        unit.accept(new ASTVisitor() {
            @Override
            public boolean visit(ClassInstanceCreation creation) {
                ASTNode parent = creation.getParent();
                boolean assigned = parent instanceof Assignment
                        && ((Assignment) parent).getRightHandSide() == creation
                        || parent instanceof VariableDeclarationFragment;
                if (assigned && creation.getAnonymousClassDeclaration() == null
                        && creation.getType() instanceof ParameterizedType) {
                    List<?> arguments = ((ParameterizedType) creation.getType()).typeArguments();
                    if (!arguments.isEmpty()) {
                        ASTNode first = (ASTNode) arguments.get(0);
                        ASTNode last = (ASTNode) arguments.get(arguments.size() - 1);
                        ranges.add(new int[] { first.getStartPosition(),
                                last.getStartPosition() + last.getLength() });
                    }
                }
                return true;
            }
        });
        StringBuilder result = new StringBuilder(code);
        for (int i = ranges.size() - 1; i >= 0; i--) {
            result.delete(ranges.get(i)[0], ranges.get(i)[1]);
        }
        return result.toString();
    }

    /** Formats like the formatter-maven-plugin of format-java.sh, including comments. */
    private static byte[] format(CodeFormatter formatter, Path file, String code) {
        String lineDelimiter = code.contains("\r\n") ? "\r\n" : "\n";
        TextEdit edit = formatter.format(
                CodeFormatter.K_COMPILATION_UNIT | CodeFormatter.F_INCLUDE_COMMENTS, code, 0,
                code.length(), 0, lineDelimiter);
        if (edit == null) {
            throw new IllegalStateException("Cannot format (syntax error?): " + file);
        }
        IDocument document = new Document(code);
        try {
            edit.apply(document);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot format " + file, e);
        }
        // like the formatter-maven-plugin (removeTrailingWhitespace)
        String formatted = TRAILING_WHITESPACE.matcher(document.get()).replaceAll("");
        return formatted.getBytes(StandardCharsets.UTF_8);
    }

    /** Reads the settings of an Eclipse formatter profile export. */
    private static Map<String, String> readProfile(Path profile) throws Exception {
        Map<String, String> options = new HashMap<>();
        NodeList settings = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(profile.toFile()).getElementsByTagName("setting");
        for (int i = 0; i < settings.getLength(); i++) {
            Element setting = (Element) settings.item(i);
            options.put(setting.getAttribute("id"), setting.getAttribute("value"));
        }
        return javaOptions(options);
    }

    private static Map<String, String> javaOptions(Map<String, String> options) {
        options.put(JavaCore.COMPILER_SOURCE, JAVA_LEVEL);
        options.put(JavaCore.COMPILER_COMPLIANCE, JAVA_LEVEL);
        options.put(JavaCore.COMPILER_CODEGEN_TARGET_PLATFORM, JAVA_LEVEL);
        return options;
    }
}
