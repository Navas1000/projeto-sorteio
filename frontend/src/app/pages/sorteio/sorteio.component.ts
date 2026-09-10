import { ChangeDetectorRef, Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../services/auth.service';
import { SorteioService } from '../../services/sorteio.service';

@Component({
  selector: 'app-sorteio',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './sorteio.component.html',
  styles: []
})
export class SorteioComponent {
  numeroMinimo = 1;
  numeroMaximo = 10;
  sessaoAtiva: any = null;
  ultimoSorteado: number | null = null;
  sorteios: any[] = [];
  mensagem = '';
  erro = '';
  criandoSessao = false;
  sorteando = false;
  resetando = false;

  constructor(private sorteioService: SorteioService, private authService: AuthService, private cdr: ChangeDetectorRef) {}

  criarSessao(): void {
    if (this.criandoSessao) return;
    this.erro = ''; this.mensagem = ''; this.criandoSessao = true;
    this.sorteioService.criarSessao(this.numeroMinimo, this.numeroMaximo).subscribe({
      next: (sessao) => {
        this.sessaoAtiva = { ...sessao };
        this.sorteios = []; this.ultimoSorteado = null; this.mensagem = 'Sessão criada!'; this.criandoSessao = false;
        this.cdr.detectChanges();
      },
      error: (err) => { this.erro = err.error?.mensagem || 'Erro ao criar sessão'; this.criandoSessao = false; this.cdr.detectChanges(); }
    });
  }

  sortear(): void {
    if (!this.sessaoAtiva || this.sorteando) return;
    this.erro = ''; this.mensagem = ''; this.sorteando = true;
    this.sorteioService.sortear(this.sessaoAtiva.idSessao).subscribe({
      next: (sorteio) => {
        this.ultimoSorteado = sorteio.numeroSorteado;
        this.sorteios = [...this.sorteios, sorteio];
        this.sessaoAtiva = { ...this.sessaoAtiva, totalSorteados: this.sorteios.length };
        this.sorteando = false;
        this.cdr.detectChanges();
      },
      error: (err) => { this.erro = err.error?.mensagem || 'Erro ao sortear'; this.sorteando = false; this.cdr.detectChanges(); }
    });
  }

  resetar(): void {
    if (!this.sessaoAtiva || this.resetando) return;
    this.erro = ''; this.resetando = true;
    this.sorteioService.resetar(this.sessaoAtiva.idSessao).subscribe({
      next: () => {
        this.sorteios = []; this.ultimoSorteado = null;
        this.sessaoAtiva = { ...this.sessaoAtiva, totalSorteados: 0 };
        this.mensagem = 'Sessão resetada!'; this.resetando = false;
        this.cdr.detectChanges();
      },
      error: (err) => { this.erro = err.error?.mensagem || 'Erro ao resetar'; this.resetando = false; this.cdr.detectChanges(); }
    });
  }

  novaSessao(): void { this.sessaoAtiva = null; this.sorteios = []; this.ultimoSorteado = null; this.mensagem = ''; this.erro = ''; }
  logout(): void { this.authService.logout(); }
}