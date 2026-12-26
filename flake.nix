{
  description = "Manage local repositories";

  inputs = {
    nixpkgs.url = "github:NixOS/nixpkgs/nixpkgs-unstable";

    treefmt-nix = {
      url = "github:numtide/treefmt-nix";
      inputs.nixpkgs.follows = "nixpkgs";
    };
  };

  outputs =
    {
      self,
      nixpkgs,
      treefmt-nix,
    }:
    let
      forAllSystems =
        f:
        nixpkgs.lib.genAttrs [
          "x86_64-linux"
          "aarch64-linux"
          "aarch64-darwin"
        ] (system: f nixpkgs.legacyPackages.${system});

      treefmt =
        pkgs:
        treefmt-nix.lib.evalModule pkgs {
          projectRootFile = "flake.nix";

          programs.nixfmt.enable = true;
          programs.scalafmt.enable = true;
        };
    in
    {
      packages = forAllSystems (pkgs: rec {
        dorerepos = pkgs.callPackage ./nix/package.nix { };
        default = dorerepos;
      });

      formatter = forAllSystems (pkgs: (treefmt pkgs).config.build.wrapper);

      checks = forAllSystems (pkgs: {
        formatting = (treefmt pkgs).config.build.check self;
        package = self.packages.${pkgs.stdenv.hostPlatform.system}.default;
      });

      devShells = forAllSystems (pkgs: {
        default = pkgs.mkShell {
          packages = [
            pkgs.clang
            pkgs.scala-cli
            pkgs.which
            pkgs.scalafmt
          ];
        };
      });
    };
}
