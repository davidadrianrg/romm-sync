#!/usr/bin/env bash
# Smoke de mando/teclado para Atril Android con un emulador o dispositivo por adb.
# Recorre las pestañas con LB/RB (L1/R1), mueve el foco con el D-pad, abre y
# cierra la ficha de detalle y guarda capturas de cada estado.
set -euo pipefail

OUT="${1:-/tmp/atril-gamepad-smoke}"
ADB="${ADB:-adb}"
mkdir -p "$OUT"

shot() {
  "$ADB" exec-out screencap -p > "$OUT/$1.png"
  echo "captura: $OUT/$1.png"
}

key() {
  "$ADB" shell input keyevent "KEYCODE_$1"
  sleep 0.4
}

# Estantería: foco inicial en la primera tarjeta y movimiento por la cuadrícula.
key DPAD_RIGHT
key DPAD_DOWN
key DPAD_LEFT
key DPAD_UP

# Abrir la ficha de detalle con A y cerrarla con B (el foco vuelve a la tarjeta).
key BUTTON_A
sleep 0.6
shot ficha_abierta
key BUTTON_B
sleep 0.6
shot ficha_cerrada

# LB/RB: pestaña anterior/siguiente (Estantería -> Biblioteca -> Plataformas -> ...).
key BUTTON_R1
sleep 0.8
shot biblioteca
key BUTTON_R1
sleep 0.8
shot plataformas
key BUTTON_R1
sleep 0.8
shot descargas
key BUTTON_R1
sleep 0.8
shot ajustes
key BUTTON_L1
sleep 0.8
shot descargas_volver

# Start abre Ajustes; B vuelve.
key BUTTON_START
sleep 0.8
shot start_ajustes
key BUTTON_B
sleep 0.6
