import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Iterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;

import soot.Scene;
import soot.SootMethod;
import soot.Unit;
import soot.Value;
import soot.jimple.InvokeExpr;
import soot.jimple.SpecialInvokeExpr;
import soot.jimple.StaticInvokeExpr;
import soot.jimple.VirtualInvokeExpr;
import soot.jimple.InterfaceInvokeExpr;
import soot.jimple.DynamicInvokeExpr;
import soot.jimple.Stmt;
import soot.jimple.AssignStmt;
import soot.jimple.Constant;
import soot.jimple.StringConstant;
import soot.jimple.NewArrayExpr;
import soot.jimple.ArrayRef;
import soot.Local;
import soot.ValueBox;
import soot.jimple.infoflow.android.SetupApplication;
import soot.jimple.infoflow.android.InfoflowAndroidConfiguration;
import soot.jimple.toolkits.callgraph.Edge;
import soot.jimple.toolkits.callgraph.ReachableMethods;
import soot.MethodOrMethodContext;

/**
 * Extract and write a call graph from an APK.
 *
 * Usage:
 * java -cp &lt;FlowDroid jars&gt;... ExtractCallGraph &lt;APK&gt; &lt;Android SDK platforms dir&gt; [output path]
 *
 * Example:
 * java -cp soot-infoflow-android/target/soot-infoflow-android-classes.jar:... ExtractCallGraph \
 *   data/downloaded_apks/app.apk \
 *   $HOME/Android/Sdk/platforms \
 *   callgraph.txt
 */
public class ExtractCallGraph {

    public static void main(String[] args) {
        if (args.length < 2) {
            System.err.println("Usage: ExtractCallGraph <APK path> <Android SDK platforms dir> [output path]");
            System.err.println("Example: ExtractCallGraph app.apk $HOME/Android/Sdk/platforms callgraph.txt");
            System.exit(1);
        }

        String apkPath = args[0];
        String androidPlatformsDir = args[1];
        String outputPath = args.length > 2 ? args[2] : "callgraph.csv";

        File apkFile = new File(apkPath);
        File androidJarDir = new File(androidPlatformsDir);

        if (!apkFile.exists()) {
            System.err.println("Error: APK not found: " + apkPath);
            System.exit(1);
        }

        if (!androidJarDir.exists()) {
            System.err.println("Error: Android SDK platforms directory not found: " + androidPlatformsDir);
            System.exit(1);
        }

        System.out.println("Analyzing APK: " + apkPath);
        System.out.println("Android SDK dir: " + androidPlatformsDir);
        System.out.println("Output file: " + outputPath);

        try {
            InfoflowAndroidConfiguration config = new InfoflowAndroidConfiguration();
            config.getAnalysisFileConfig().setTargetAPKFile(apkFile);
            config.getAnalysisFileConfig().setAndroidPlatformDir(androidJarDir);

            config.setIgnoreFlowsInSystemPackages(false);
            config.getCallbackConfig().setEnableCallbacks(true);

            SetupApplication setupApp = new SetupApplication(config);

            System.out.println("Building call graph...");
            long startTime = System.currentTimeMillis();

            try {
                setupApp.constructCallgraph();
                long endTime = System.currentTimeMillis();
                System.out.println("Call graph built in " + (endTime - startTime) / 1000.0 + " s");
            } catch (RuntimeException e) {
                System.err.println("Warning: error while building call graph: " + e.getMessage());
                System.err.println("Trying to export any partial call graph...");
            }

            if (!Scene.v().hasCallGraph()) {
                System.err.println("Error: call graph missing after build");
                System.err.println("Hint: phantom classes (e.g. AndroidX) may cause this.");
                System.err.println("Try a newer FlowDroid or narrow component analysis.");
                System.exit(1);
            }

            Object callGraph = Scene.v().getCallGraph();
            System.out.println("Call graph is available");

            System.out.println("Writing call graph to: " + outputPath);
            writeCallGraphToFile(outputPath);

            System.out.println("Done. Saved to: " + outputPath);

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    /** Write the call graph to a CSV file. */
    private static void writeCallGraphToFile(String outputPath) throws IOException {
        FileWriter writer = new FileWriter(outputPath);

        try {
            writer.write("srcSignature,tgtSignature,edgeType,srcClass,tgtClass,Call site,RequestedPermissions\n");

            int edgeCount = 0;

            Object callGraphObj = Scene.v().getCallGraph();

            ReachableMethods reachableMethods = Scene.v().getReachableMethods();
            reachableMethods.update();

            for (Iterator<MethodOrMethodContext> methodIt = reachableMethods.listener(); methodIt.hasNext();) {
                MethodOrMethodContext mom = methodIt.next();
                SootMethod method = mom.method();

                if (method == null || !method.hasActiveBody()) {
                    continue;
                }

                for (Unit unit : method.getActiveBody().getUnits()) {
                    if (unit instanceof Stmt) {
                        Stmt stmt = (Stmt) unit;

                        if (stmt.containsInvokeExpr()) {
                            try {
                                Object cg = Scene.v().getCallGraph();
                                java.lang.reflect.Method edgesOutOfMethod = cg.getClass().getMethod("edgesOutOf", Unit.class);
                                @SuppressWarnings("unchecked")
                                Iterator<Edge> edgeIt = (Iterator<Edge>) edgesOutOfMethod.invoke(cg, stmt);

                                while (edgeIt.hasNext()) {
                                    Edge edge = edgeIt.next();
                                    edgeCount++;

                                    SootMethod srcMethod = edge.src();
                                    SootMethod tgtMethod = edge.getTgt().method();

                                    String srcMethodSig = formatMethodSignature(srcMethod);
                                    String tgtMethodSig = formatMethodSignature(tgtMethod);
                                    String edgeType = extractEdgeType(stmt);
                                    String srcClass = getClassName(srcMethod);
                                    String tgtClass = getClassName(tgtMethod);
                                    String callSite = stmt.toString();

                                    String requestedPermissions = "";
                                    if (isPermissionRequestCall(tgtMethodSig)) {
                                        Set<String> perms = extractRequestedPermissions(srcMethod, stmt);
                                        requestedPermissions = String.join(",", perms);
                                    }

                                    writer.write(escapeCsvField(srcMethodSig) + ",");
                                    writer.write(escapeCsvField(tgtMethodSig) + ",");
                                    writer.write(escapeCsvField(edgeType) + ",");
                                    writer.write(escapeCsvField(srcClass) + ",");
                                    writer.write(escapeCsvField(tgtClass) + ",");
                                    writer.write(escapeCsvField(callSite) + ",");
                                    writer.write(escapeCsvField(requestedPermissions) + "\n");
                                }
                            } catch (Exception e) {
                                System.err.println("Warning: could not iterate call graph edges: " + e.getMessage());
                            }
                        }
                    }
                }
            }

            System.out.println("Total edges: " + edgeCount);

        } finally {
            writer.close();
        }
    }

    /** Format a Soot method as a single-line signature string. */
    private static String formatMethodSignature(SootMethod method) {
        if (method == null) {
            return "null";
        }

        String className = method.getDeclaringClass().getName();
        String methodName = method.getName();
        String returnType = method.getReturnType().toString();

        StringBuilder paramsBuilder = new StringBuilder();
        java.util.List<soot.Type> paramTypes = method.getParameterTypes();
        for (int i = 0; i < paramTypes.size(); i++) {
            if (i > 0) {
                paramsBuilder.append(",");
            }
            paramsBuilder.append(paramTypes.get(i).toString());
        }
        String params = paramsBuilder.toString();

        return String.format("%s.%s(%s)%s", className, methodName, params, returnType);
    }

    /**
     * Classify invoke kind from the statement.
     * @param stmt invoke site
     * @return SPECIAL, STATIC, VIRTUAL, INTERFACE, DYNAMIC, or CLINIT
     */
    private static String extractEdgeType(Stmt stmt) {
        if (stmt == null || !stmt.containsInvokeExpr()) {
            return "UNKNOWN";
        }

        InvokeExpr invokeExpr = stmt.getInvokeExpr();

        if (invokeExpr.getMethod().getName().equals("<clinit>")) {
            return "CLINIT";
        }

        if (invokeExpr instanceof SpecialInvokeExpr) {
            return "SPECIAL";
        } else if (invokeExpr instanceof StaticInvokeExpr) {
            return "STATIC";
        } else if (invokeExpr instanceof VirtualInvokeExpr) {
            return "VIRTUAL";
        } else if (invokeExpr instanceof InterfaceInvokeExpr) {
            return "INTERFACE";
        } else if (invokeExpr instanceof DynamicInvokeExpr) {
            return "DYNAMIC";
        }

        return "UNKNOWN";
    }

    /** Declaring class name of the method. */
    private static String getClassName(SootMethod method) {
        if (method == null || method.getDeclaringClass() == null) {
            return "null";
        }
        return method.getDeclaringClass().getName();
    }

    /** True if this looks like a runtime permission request. */
    private static boolean isPermissionRequestCall(String methodSignature) {
        if (methodSignature == null) {
            return false;
        }
        return methodSignature.contains("requestPermissions") &&
               (methodSignature.contains("ActivityCompat") ||
                methodSignature.contains("Activity.requestPermissions") ||
                methodSignature.contains("Fragment.requestPermissions"));
    }

    /**
     * Collect permission strings (android.permission.*) from the method body.
     */
    private static Set<String> extractRequestedPermissions(SootMethod method, Stmt requestStmt) {
        Set<String> permissions = new HashSet<>();

        if (method == null || !method.hasActiveBody()) {
            return permissions;
        }

        try {
            for (Unit unit : method.getActiveBody().getUnits()) {
                if (unit instanceof Stmt) {
                    Stmt stmt = (Stmt) unit;

                    extractStringConstantsFromStmt(stmt, permissions);

                    extractPermissionsFromArrayInit(stmt, permissions);
                }
            }
        } catch (Exception e) {
            System.err.println("Warning: failed to extract permissions: " + e.getMessage());
        }

        return permissions;
    }

    /** Pull string constants that look like permission names from a statement. */
    private static void extractStringConstantsFromStmt(Stmt stmt, Set<String> permissions) {
        for (ValueBox useBox : stmt.getUseBoxes()) {
            Value value = useBox.getValue();
            if (value instanceof StringConstant) {
                StringConstant strConst = (StringConstant) value;
                String str = strConst.value;
                if (str != null && str.contains("android.permission.")) {
                    permissions.add(str);
                }
            }
        }

        if (stmt instanceof AssignStmt) {
            AssignStmt assignStmt = (AssignStmt) stmt;
            Value rightOp = assignStmt.getRightOp();
            if (rightOp instanceof StringConstant) {
                StringConstant strConst = (StringConstant) rightOp;
                String str = strConst.value;
                if (str != null && str.contains("android.permission.")) {
                    permissions.add(str);
                }
            }
        }
    }

    /** Placeholder for array-init based extraction (mostly covered by string constants). */
    private static void extractPermissionsFromArrayInit(Stmt stmt, Set<String> permissions) {
        if (!(stmt instanceof AssignStmt)) {
            return;
        }

        AssignStmt assignStmt = (AssignStmt) stmt;
        Value rightOp = assignStmt.getRightOp();

        if (rightOp instanceof NewArrayExpr) {
            NewArrayExpr newArray = (NewArrayExpr) rightOp;
        }
    }

    /**
     * Escape a CSV field for Python/pandas import.
     * Rules: wrap in quotes if needed; double internal quotes.
     */
    private static String escapeCsvField(String field) {
        if (field == null) {
            return "";
        }

        boolean needsQuoting = field.contains(",") || field.contains("\"") || field.contains("\n") || field.contains("\r");

        if (needsQuoting) {
            String escaped = field.replace("\"", "\"\"");
            return "\"" + escaped + "\"";
        }

        return field;
    }
}
