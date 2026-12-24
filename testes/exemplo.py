"""Troca as notícias por textos de exemplo, para os prints do README. Clima e cotações ficam."""
import json, sys, time
d = json.load(sys.stdin)
agora = int(time.time() * 1000)
LEAD = 'O lead da matéria aparece aqui, em duas ou três linhas. Para ler o texto completo, basta apontar o celular para o código.'
for i, (tema, titulo, veiculo, minutos) in enumerate([
        ('Economia', 'Manchete de economia, com espaço para até duas linhas de texto na tela', 'Veículo A', 12),
        ('Política', 'Manchete de política, a mais recente entre os veículos escolhidos', 'Veículo B', 35),
        ('Rio', 'Manchete sobre a cidade do Rio de Janeiro', 'Veículo C', 60)]):
    d[f'tema_{i}'] = dict(veiculo=veiculo, titulo=titulo, lead=LEAD, tema=tema,
                          link='https://github.com/pedroagiar', quando=agora - minutos * 60_000)
json.dump(d, sys.stdout, ensure_ascii=False)
