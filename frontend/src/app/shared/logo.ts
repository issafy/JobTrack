import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { Icon } from './icon';

@Component({
  selector: 'app-logo',
  imports: [Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span class="mark" [style.width.px]="size()" [style.height.px]="size()">
      <app-icon name="briefcase" [size]="size() * 0.53" [stroke]="2" />
    </span>
    <span class="word" [style.font-size.px]="size() * 0.6">JobTrack</span>
  `,
  styles: `
    :host { display: inline-flex; align-items: center; gap: 10px; }
    .mark {
      display: flex; align-items: center; justify-content: center;
      border-radius: 26%; background: var(--jt-accent); color: #fff;
    }
    .word { font-family: var(--jt-font-display); font-weight: 700; }
  `,
})
export class Logo {
  readonly size = input(34);
}
