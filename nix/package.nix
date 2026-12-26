{
  lib,
  stdenv,
  clang,
  git,
  gh,
  installShellFiles,
  makeBinaryWrapper,
  scala-cli,
  which,

  # Name of the installed command.
  programName ? "dorerepos",
}:

assert lib.assertMsg (
  builtins.match "[A-Za-z0-9_-]+" programName != null
) "dorerepos: invalid programName: ${programName}";

let
  version = "0.1.0";

  src = lib.fileset.toSource {
    root = ../.;
    fileset = lib.fileset.unions [
      ../project.scala
      ../src
    ];
  };

  nativeBuildInputs = [
    clang
    scala-cli
    which
  ];

  package = extraFlags: ''
    export HOME=$TMPDIR/home
    mkdir -p "$HOME"
    scala-cli --power package . --server=false --native-mode release-fast ${extraFlags} -o program
  '';

  deps = stdenv.mkDerivation {
    name = "dorerepos-deps";
    inherit src nativeBuildInputs;

    buildPhase = ''
      runHook preBuild
      export COURSIER_CACHE=$TMPDIR/cache
      ${package ""}
      runHook postBuild
    '';

    installPhase = ''
      runHook preInstall
      find "$COURSIER_CACHE" -type f \( -name '.*' -o -name 'maven-metadata*' -o -name '*.lock' \) -delete
      find "$COURSIER_CACHE" -type d -empty -delete
      cp -r "$COURSIER_CACHE" $out
      runHook postInstall
    '';

    dontFixup = true;

    outputHashMode = "recursive";
    outputHash = "sha256-BFfrHQZFSpmAGt8QsL9nPk2oDrjVafwbGdyfmExY/x0=";
  };
in
stdenv.mkDerivation {
  pname = programName;
  inherit version src;

  nativeBuildInputs = nativeBuildInputs ++ [
    installShellFiles
    makeBinaryWrapper
  ];

  postPatch = ''
    substituteInPlace src/BuildConfig.scala \
      --replace-fail '"dorerepos"' '"${programName}"'
  '';

  buildPhase = ''
    runHook preBuild
    cp -r ${deps} $TMPDIR/cache
    chmod -R u+w $TMPDIR/cache
    export COURSIER_CACHE=$TMPDIR/cache
    ${package "--offline"}
    runHook postBuild
  '';

  installPhase = ''
    runHook preInstall
    install -Dm755 program $out/bin/${programName}
    runHook postInstall
  '';

  # Prefer git and gh of the user, and fall back to the ones in nixpkgs.
  postFixup = ''
    wrapProgram $out/bin/${programName} \
      --suffix PATH : ${
        lib.makeBinPath [
          git
          gh
        ]
      }
  ''
  + lib.optionalString (stdenv.buildPlatform.canExecute stdenv.hostPlatform) ''
    installShellCompletion --cmd ${programName} \
      --bash <($out/bin/${programName} completions bash) \
      --fish <($out/bin/${programName} completions fish) \
      --zsh <($out/bin/${programName} completions zsh)
  '';

  passthru = { inherit deps; };

  meta = {
    description = "Manage local repositories";
    homepage = "https://github.com/nsfisis/dorerepos";
    license = lib.licenses.mit;
    mainProgram = programName;
    platforms = lib.platforms.unix;
  };
}
