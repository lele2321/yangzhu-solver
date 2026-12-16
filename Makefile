CC ?= gcc
CFLAGS ?= -O3 -pthread

solver: src_c/solver_cli.c src_c/solver.c
	$(CC) $(CFLAGS) -o solver src_c/solver_cli.c

clean:
	rm -f solver
