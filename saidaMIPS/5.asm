.data
a: .float 0.0
b: .float 0.0
const_float_0: .float 10.5
const_float_1: .float 5.5

.text
.globl main

main:
    la $t9, const_float_0
    l.s $f2, 0($t9)
    la $t9, a
    s.s $f2, 0($t9)
    la $t9, const_float_1
    l.s $f2, 0($t9)
    la $t9, b
    s.s $f2, 0($t9)
    la $t9, a
    l.s $f2, 0($t9)
    la $t9, b
    l.s $f4, 0($t9)
    li $t0, 0
    c.lt.s $f4, $f2
    bc1t rel_true_3
    nop
    j rel_end_4
    nop
rel_true_3:
    li $t0, 1
rel_end_4:
    beq $t0, $zero, L_if_fim_2
    li $t0, 1
    move $a0, $t0
    li $v0, 1
    syscall
L_if_fim_2:
    la $t9, a
    l.s $f2, 0($t9)
    la $t9, b
    l.s $f4, 0($t9)
    li $t0, 0
    c.lt.s $f2, $f4
    bc1t rel_true_6
    nop
    j rel_end_7
    nop
rel_true_6:
    li $t0, 1
rel_end_7:
    beq $t0, $zero, L_if_fim_5
    li $t0, 2
    move $a0, $t0
    li $v0, 1
    syscall
L_if_fim_5:
    la $t9, a
    l.s $f2, 0($t9)
    la $t9, b
    l.s $f4, 0($t9)
    li $t0, 0
    c.eq.s $f2, $f4
    bc1t rel_true_9
    nop
    j rel_end_10
    nop
rel_true_9:
    li $t0, 1
rel_end_10:
    beq $t0, $zero, L_if_fim_8
    li $t0, 3
    move $a0, $t0
    li $v0, 1
    syscall
L_if_fim_8:
    la $t9, a
    l.s $f2, 0($t9)
    la $t9, b
    l.s $f4, 0($t9)
    li $t0, 0
    c.eq.s $f2, $f4
    bc1f rel_true_12
    nop
    j rel_end_13
    nop
rel_true_12:
    li $t0, 1
rel_end_13:
    beq $t0, $zero, L_if_fim_11
    li $t0, 4
    move $a0, $t0
    li $v0, 1
    syscall
L_if_fim_11:
    la $t9, a
    l.s $f2, 0($t9)
    la $t9, b
    l.s $f4, 0($t9)
    li $t0, 0
    c.le.s $f4, $f2
    bc1t rel_true_15
    nop
    j rel_end_16
    nop
rel_true_15:
    li $t0, 1
rel_end_16:
    beq $t0, $zero, L_if_fim_14
    li $t0, 5
    move $a0, $t0
    li $v0, 1
    syscall
L_if_fim_14:
    la $t9, a
    l.s $f2, 0($t9)
    la $t9, b
    l.s $f4, 0($t9)
    li $t0, 0
    c.le.s $f2, $f4
    bc1t rel_true_18
    nop
    j rel_end_19
    nop
rel_true_18:
    li $t0, 1
rel_end_19:
    beq $t0, $zero, L_if_fim_17
    li $t0, 6
    move $a0, $t0
    li $v0, 1
    syscall
L_if_fim_17:
    li $t0, 0
    move $a0, $t0
    li $v0, 17
    syscall

    li $v0, 10
    syscall
