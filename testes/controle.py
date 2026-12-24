"""Gera um controle remoto Bluetooth falso (HID, igual ao tipo do controle do Fire TV)."""
import json, sys
USO = {'mais': 0xE9, 'menos': 0xEA, 'mudo': 0xE2, 'voltar': 0xB4, 'avancar': 0xB3, 'home': 0x223}
DESC = [0x05,0x0C,0x09,0x01,0xA1,0x01,0x15,0x00,0x26,0xFF,0x03,0x19,0x00,0x2A,0xFF,0x03,
        0x75,0x10,0x95,0x01,0x81,0x00,0xC0]
fora = [dict(id=1, command='register', name='Controle simulado', vid=0x0171, pid=0x0419, descriptor=DESC),
        dict(id=1, command='delay', duration=2500)]
for b in sys.argv[1:]:
    b, espera = (b[:-6], 1300) if b.endswith('_longo') else (b, 120)
    fora += [dict(id=1, command='report', report=[USO[b] & 255, USO[b] >> 8]),
             dict(id=1, command='delay', duration=espera),
             dict(id=1, command='report', report=[0, 0]),
             dict(id=1, command='delay', duration=350)]
fora.append(dict(id=1, command='delay', duration=1500))
print('\n'.join(json.dumps(x) for x in fora))
