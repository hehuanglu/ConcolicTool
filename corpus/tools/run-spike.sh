#!/bin/sh
set -u

ROOT_DIR=$1
OUT_ROOT="$ROOT_DIR/spike-results"
CP_FILE=/tmp/jcat-corpus-classpath.txt
RUNNER_CLASSES=/tmp/jcat-corpus-runner
Z3_DIR="$ROOT_DIR/original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin"
RUN_CP="$RUNNER_CLASSES:$ROOT_DIR/original-tool/core-engine/cfg/target/classes:$(tr -d '\n' < "$CP_FILE")"

run_case() {
    category=$1
    case_id=$2
    class_name=$3
    method_name=$4
    package_path=$5
    baseline_dir="$ROOT_DIR/corpus/$category/$case_id"
    out_dir="$OUT_ROOT/$category/$case_id"
    source_root="/tmp/jcat-spike-$case_id/project/src/main/java"
    source_dir="$source_root"
    if [ -n "$package_path" ]; then source_dir="$source_root/$package_path"; fi
    mkdir -p "$source_dir" "$out_dir"
    cp "$baseline_dir/input.java" "$source_dir/$class_name.java"
    if [ "$case_id" = "nested-source-root" ]; then
        mkdir -p "$source_root/app/shared"
        cp "$baseline_dir/src/main/java/app/shared/Helper.java" "$source_root/app/shared/Helper.java"
    fi

    log_file="$out_dir/run-log.txt"
    perl -e 'alarm 60; exec @ARGV' java -cp "$RUN_CP" -Dz3.native.dir="$Z3_DIR" \
        corpus.tools.CorpusRunner "$source_dir/$class_name.java" "$method_name" "$class_name.java" \
        > "$log_file" 2>&1
    exit_code=$?

    if grep -Eq 'HỆ THỐNG CRASH|Lỗi nghiêm trọng làm dừng quá trình Test|Compilation failed|Exception in thread' "$log_file"; then
        status=crash
    elif [ "$exit_code" -eq 0 ] && grep -q 'CORPUS_RESULT=' "$log_file"; then
        status=success
    elif [ "$exit_code" -eq 142 ]; then
        status=timeout
    else
        status=crash
    fi

    if [ -f "$ROOT_DIR/original-tool/core-engine/cfg/src/main/java/data/clonedProject/TestDriver.java" ]; then
        cp "$ROOT_DIR/original-tool/core-engine/cfg/src/main/java/data/clonedProject/TestDriver.java" "$out_dir/driver.java"
    fi
    trace="$ROOT_DIR/original-tool/core-engine/cfg/src/main/java/data/testDriverData/runTestDriverData.txt"
    if [ -f "$trace" ]; then cp "$trace" "$out_dir/execution-trace.txt"; fi
    printf '{"caseId":"%s","category":"%s","status":"%s","exitCode":%s}\n' \
        "$case_id" "$category" "$status" "$exit_code" > "$out_dir/status.json"
    printf '%s|%s|%s|%s\n' "$case_id" "$category" "$status" "$exit_code"
}

run_case primitive primitive-basic PrimitiveBasic classify ''
run_case primitive primitive-overflow PrimitiveOverflow overflow ''
run_case string string-basic StringBasic inspect ''
run_case string string-substring StringSubstring slice ''
run_case array-collection array-index ArrayIndex read ''
run_case array-collection list-get-size ListGetSize first ''
run_case object-field object-field-basic ObjectFieldBasic read ''
run_case object-field object-alias-shadow ObjectAliasShadow update ''
run_case loop loop-for-while LoopForWhile sum ''
run_case loop loop-enhanced-for LoopEnhancedFor sum ''
run_case ternary-logical ternary-return TernaryReturn choose ''
run_case ternary-logical logical-assignment LogicalAssignment check ''
run_case mock-boundary mock-static MockStatic calculate ''
run_case mock-boundary mock-object-return MockObjectReturn calculate ''
run_case package-relocation package-basic PackageBasic identity alpha/beta
run_case package-relocation nested-source-root NestedSourceRoot apply app/feature

run_case determinism repeated-primitive-basic RepeatedPrimitiveBasic classify ''
det_dir="$OUT_ROOT/determinism/repeated-primitive-basic"
cp "$det_dir/run-log.txt" "$det_dir/run-1.log"
cp "$det_dir/driver.java" "$det_dir/driver-1.java" 2>/dev/null || true
cp "$det_dir/execution-trace.txt" "$det_dir/trace-1.txt" 2>/dev/null || true
run_case determinism repeated-primitive-basic RepeatedPrimitiveBasic classify ''
cp "$det_dir/run-log.txt" "$det_dir/run-2.log"
cp "$det_dir/driver.java" "$det_dir/driver-2.java" 2>/dev/null || true
cp "$det_dir/execution-trace.txt" "$det_dir/trace-2.txt" 2>/dev/null || true
diff -u "$det_dir/driver-1.java" "$det_dir/driver-2.java" > "$det_dir/driver.diff" 2>/dev/null || true
diff -u "$det_dir/trace-1.txt" "$det_dir/trace-2.txt" > "$det_dir/trace.diff" 2>/dev/null || true
