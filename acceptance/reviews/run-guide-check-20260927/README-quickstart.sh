(
  set -eu
  cd /Users/hahoangloc/Working/ConcolicTool

  CACHE="$PWD/acceptance/runs/m2-closure-20260927/dependency-cache"
  NATIVE="$PWD/original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin"

  java -version
  mvn -version
  mvn -o -Dmaven.repo.local="$CACHE" -f finaltool/pom.xml \
    compile dependency:build-classpath \
    -Dmdep.includeScope=runtime \
    -Dmdep.outputFile="$PWD/finaltool/target/runtime-classpath.txt"

  PROJECT="$PWD/finaltool/examples/primitive"
  SOURCE="$PROJECT/src/main/java"
  METHOD='demo.Calculator#classify(IZ)I'
  MODE=BRANCH
  RUN_ROOT="$(mktemp -d "$PWD/acceptance/runs/manual-demo.XXXXXX")"
  OUT="$RUN_ROOT/result"
  CP="$PWD/finaltool/target/classes:$(cat finaltool/target/runtime-classpath.txt)"

  echo "OUTPUT=$OUT"
  java -cp "$CP" jcat.cli.PrimitiveCheck \
    "$PROJECT" "$SOURCE" "$METHOD" "$OUT" "$NATIVE" "$MODE"

  cat "$OUT/result.txt"
  cat "$OUT/cfg-goals.txt"
  cat "$OUT/input-0/values.txt"
)
