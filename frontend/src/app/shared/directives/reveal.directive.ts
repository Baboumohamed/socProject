import { Directive, ElementRef, OnDestroy, OnInit, inject, input } from '@angular/core';

/**
 * Scroll-reveal that fails safe: content already on screen at load is never hidden,
 * reduced-motion users get no animation, and all helper classes are removed after the
 * transition so they cannot interfere with hover effects or leave content invisible.
 * Usage: <div appReveal> or <div [appReveal]="120"> (delay in ms).
 */
@Directive({ selector: '[appReveal]', standalone: true })
export class RevealDirective implements OnInit, OnDestroy {
  private readonly el = inject<ElementRef<HTMLElement>>(ElementRef);
  readonly appReveal = input<number | string>(0);
  private observer?: IntersectionObserver;
  private timer?: ReturnType<typeof setTimeout>;

  ngOnInit(): void {
    const node = this.el.nativeElement;
    const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (reduceMotion || typeof IntersectionObserver === 'undefined') return;
    if (node.getBoundingClientRect().top < window.innerHeight * 0.92) return;

    const delay = Number(this.appReveal()) || 0;
    node.classList.add('reveal');
    node.style.setProperty('--reveal-delay', `${delay}ms`);

    this.observer = new IntersectionObserver(
      ([entry]) => {
        if (!entry.isIntersecting) return;
        node.classList.add('reveal-in');
        this.observer?.disconnect();
        this.timer = setTimeout(() => {
          node.classList.remove('reveal', 'reveal-in');
          node.style.removeProperty('--reveal-delay');
        }, 900 + delay);
      },
      { threshold: 0.1, rootMargin: '0px 0px -6% 0px' },
    );
    this.observer.observe(node);
  }

  ngOnDestroy(): void {
    this.observer?.disconnect();
    clearTimeout(this.timer);
  }
}
