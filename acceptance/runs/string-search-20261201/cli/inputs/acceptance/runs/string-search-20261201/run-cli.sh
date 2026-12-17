set -eu
java11=$1
classpath=$2
root="$PWD/acceptance/runs/string-search-20261201"
native="$PWD/original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin"
export PATH="$(dirname "$java11"):$PATH"
mkdir "$root/cli-results"
for method in contains starts startsAt ends index indexAt; do
    desc='(Ljava/lang/String;)Z'
    case "$method" in
        startsAt|indexAt) desc='(Ljava/lang/String;I)Z' ;;
    esac
    "$java11" -cp "$classpath" jcat.cli.PrimitiveCheck \
        "$root/cli-fixture" "$root/cli-fixture/src/main/java" "SearchCli#$method$desc" \
        "$root/cli-results/$method" "$native" BRANCH
done
