# Threshold secret sharing

A Java demonstration of how three participants can reconstruct a message from a set of five shares. A second experiment averages shares of seven numbers in a finite field and compares the reconstructed result with the direct modular average.

## Try a reproducible example

```sh
mkdir -p build
javac -d build HW3Solution.java
java -cp build HW3Solution --seed 42 --message "Example" --output-dir demo
```

Inspect the generated results, then change the seed and compare the shares. Seeded mode is deterministic. This educational demo writes secret material and shares together. Use synthetic data only.
