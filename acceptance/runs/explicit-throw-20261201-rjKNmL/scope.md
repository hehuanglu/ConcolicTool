D02/D04/D16, A03/A05 and JLS SE 11 §14.18 and §11.2.2.
An explicit throw evaluates its operand before the exceptional exit.
Any exception in operand evaluation takes precedence. Literal null
throws NullPointerException. Replay compares the concrete exception class
on original source. Scope: direct construction of modeled JDK exceptions
and literal null. CLI regression covers normal and exceptional paths,
conditional message evaluation and division failure. Custom constructors
serve as a negative control. Neighboring tests cover CFG and replay.
