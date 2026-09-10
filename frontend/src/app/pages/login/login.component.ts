import { ChangeDetectorRef, Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, RouterLink],
  templateUrl: './login.component.html',
  styles: []
})
export class LoginComponent {
  email = '';
  senha = '';
  erro = '';
  enviando = false;

  constructor(private authService: AuthService, private router: Router, private cdr: ChangeDetectorRef) {}

  login(): void {
    if (this.enviando) return;
    this.erro = '';
    this.enviando = true;

    this.authService.login(this.email, this.senha).subscribe({
      next: () => {
        this.enviando = false;
        this.router.navigateByUrl('/sorteio').then(() => this.cdr.detectChanges());
      },
      error: (err) => {
        this.enviando = false;
        this.erro = err.error?.mensagem || 'Email ou senha inválidos';
        this.cdr.detectChanges();
      }
    });
  }
}