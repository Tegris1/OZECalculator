import { useEffect, useMemo, useRef, useState } from 'react';
import type { KeyboardEvent, PointerEvent } from 'react';
import { DAY_IN_MS, LONDON, londonMidnight } from './dailyMix';
import type { DailyMix, GenerationSlot } from './dailyMix';

const sourceStyles = [
  { key: 'coal', name: 'Coal', color: '#985860' },
  { key: 'oil', name: 'Oil', color: '#cc7585' },
  { key: 'gas', name: 'Gas', color: '#8968a7' },
  { key: 'nuclear', name: 'Nuclear', color: '#29928c' },
  { key: 'imports', name: 'Imports', color: '#a3aebd' },
  { key: 'hydro', name: 'Hydropower', color: '#6295c2' },
  { key: 'wind', name: 'Wind', color: '#426fa2' },
  { key: 'solar', name: 'Solar', color: '#e49968' },
  { key: 'biomass', name: 'Biomass', color: '#ab885f' },
  { key: 'other', name: 'Other', color: '#7d9d70' },
];

const extraColors = ['#718070', '#c4a351', '#ac7892', '#7283ae'];
const knownSourceKeys = new Set(sourceStyles.map(({ key }) => key));
const dayLabel = new Intl.DateTimeFormat('en-GB', {
  day: 'numeric', month: 'short', timeZone: 'UTC',
});
const slotLabel = new Intl.DateTimeFormat('en-GB', {
  day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit', timeZone: LONDON, timeZoneName: 'short',
});
const percentageLabel = new Intl.NumberFormat('en-GB', { maximumFractionDigits: 1 });

type StackedSlot = GenerationSlot & {
  from: number;
  to: number;
  layers: { lower: number; upper: number }[];
};

function prepareChart(days: DailyMix[]) {
  const rawSlots = days.flatMap((day) => day.slots);
  const sourceKeys = new Set(rawSlots.flatMap((slot) => Object.keys(slot.percentageBySource)));
  const sources = sourceStyles.filter(({ key }) => sourceKeys.has(key));
  const extraSources = Array.from(sourceKeys).filter((key) => !knownSourceKeys.has(key));
  sources.push(...extraSources.map((key, index) => ({
    key,
    name: key.replace(/[_-]/g, ' ').replace(/^./, (letter) => letter.toUpperCase()),
    color: extraColors[index % extraColors.length],
  })));

  const slots = rawSlots.map((slot): StackedSlot => {
    let total = 0;
    const layers = sources.map(({ key }) => {
      const lower = total;
      total += slot.percentageBySource[key] ?? 0;
      return { lower, upper: total };
    });
    return { ...slot, from: Date.parse(slot.start), to: Date.parse(slot.end), layers };
  });

  const segments: StackedSlot[][] = [];
  for (const slot of slots) {
    const previous = segments.at(-1);
    if (previous?.at(-1)?.to === slot.from) {
      previous.push(slot);
    } else {
      segments.push([slot]);
    }
  }

  const calendar = days.map(({ date }) => {
    const utcDate = Date.parse(date);
    return {
      date,
      label: dayLabel.format(utcDate),
      from: londonMidnight(utcDate),
      to: londonMidnight(utcDate + DAY_IN_MS),
    };
  });

  return {
    calendar,
    segments,
    slots,
    sources,
    maxShare: Math.max(100, ...slots.map((slot) => slot.layers.at(-1)?.upper ?? 0)),
  };
}

function areaPath(
  segment: StackedSlot[], index: number, x: (time: number) => number, y: (share: number) => number,
) {
  const last = segment[segment.length - 1];
  const top = segment.map((slot) => `${x(slot.from)},${y(slot.layers[index].upper)}`);
  const bottom = segment.map((slot) => `${x(slot.from)},${y(slot.layers[index].lower)}`).reverse();
  return `M${top.join(' L')} L${x(last.to)},${y(last.layers[index].upper)} L${x(last.to)},${y(last.layers[index].lower)} L${bottom.join(' L')} Z`;
}

function spaceLabels(anchors: number[], top: number, bottom: number) {
  const gap = Math.min(20, (bottom - top) / Math.max(1, anchors.length - 1));
  const positions: number[] = [];
  for (const anchor of anchors) {
    positions.push(Math.max(anchor, (positions.at(-1) ?? (top - gap)) + gap));
  }
  let limit = bottom;
  for (let i = positions.length - 1; i >= 0; i--) {
    positions[i] = Math.min(positions[i], limit);
    limit = positions[i] - gap;
  }
  return positions;
}

export default function MixChart({ days }: { days: DailyMix[] }) {
  const frame = useRef<HTMLDivElement>(null);
  const [dimensions, setDimensions] = useState({ width: 0, height: 0 });
  const [activeIndex, setActiveIndex] = useState<number | null>(null);
  const { calendar, segments, slots, sources, maxShare } = useMemo(() => prepareChart(days), [days]);

  useEffect(() => {
    const element = frame.current;
    if (!element) return;
    const observer = new ResizeObserver(([entry]) => {
      setDimensions({ width: entry.contentRect.width, height: entry.contentRect.height });
    });
    observer.observe(element);
    return () => observer.disconnect();
  }, []);

  const { width, height } = dimensions;
  const last = slots[slots.length - 1];
  const from = calendar[0].from;
  const to = calendar[calendar.length - 1].to;
  const sideLabels = width >= 720 && sources.length <= 13;
  const left = 51;
  const right = Math.max(left + 1, width - (sideLabels ? 148 : 12));
  const top = 14;
  const bottom = Math.max(top + 1, height - 33);
  const x = (time: number) => left + ((time - from) / (to - from)) * (right - left);
  const y = (share: number) => bottom - (share / maxShare) * (bottom - top);
  const active = activeIndex === null ? undefined : slots[activeIndex];
  const activeX = active ? x((active.from + active.to) / 2) : 0;
  const hasGaps = segments.length > 1 || slots[0].from > from || last.to < to;

  const labels = sources.map((source, index) => {
    const { upper, lower } = last.layers[index];
    return { ...source, anchor: y((upper + lower) / 2) };
  }).reverse();
  const labelPositions = spaceLabels(labels.map(({ anchor }) => anchor), top + 8, bottom - 6);
  const lineStart = x(last.to) >= right - 28 ? x(last.to) : right;

  function inspectPointer(event: PointerEvent<HTMLDivElement>) {
    const bounds = event.currentTarget.getBoundingClientRect();
    const point = event.clientX - bounds.left;
    const pointerY = event.clientY - bounds.top;
    if (point < left || point >= right || pointerY < top || pointerY > bottom) {
      setActiveIndex(null);
      return;
    }
    const time = from + ((point - left) / (right - left)) * (to - from);
    const index = slots.findIndex((slot) => time >= slot.from && time < slot.to);
    setActiveIndex(index === -1 ? null : index);
  }

  function inspectKeyboard(event: KeyboardEvent<HTMLDivElement>) {
    if (!['ArrowLeft', 'ArrowRight', 'Home', 'End', 'Escape'].includes(event.key)) return;
    event.preventDefault();
    switch (event.key) {
      case 'Home': setActiveIndex(0); break;
      case 'End': setActiveIndex(slots.length - 1); break;
      case 'Escape': setActiveIndex(null); break;
      case 'ArrowLeft': setActiveIndex((index) => Math.max(0, (index ?? 1) - 1)); break;
      case 'ArrowRight': setActiveIndex((index) => Math.min(slots.length - 1, (index ?? -1) + 1)); break;
    }
  }

  return (
    <>
      <div
        className="plot-frame"
        ref={frame}
        tabIndex={0}
        aria-label="Generation share by source. Use the left and right arrow keys to inspect each half hour."
        onKeyDown={inspectKeyboard}
        onBlur={() => setActiveIndex(null)}
        onPointerMove={inspectPointer}
        onPointerDown={inspectPointer}
        onPointerLeave={() => setActiveIndex(null)}
      >
        {width > 0 && height > 0 && (
          <svg className="plot" viewBox={`0 0 ${width} ${height}`} aria-hidden="true">
            {[0, 25, 50, 75, 100].map((share) => (
              <g key={share}>
                <line className={share === 0 ? 'axis-line' : 'grid-line'} x1={left} x2={right} y1={y(share)} y2={y(share)} />
                <text className="axis-text" x={left - 10} y={y(share)} textAnchor="end" dominantBaseline="middle">{share}%</text>
              </g>
            ))}
            {calendar.map((day) => (
              <g key={day.date}>
                <line className="grid-line" x1={x(day.from)} x2={x(day.from)} y1={top} y2={bottom} />
                <text className="axis-text" x={x((day.from + day.to) / 2)} y={bottom + 25} textAnchor="middle">{day.label}</text>
              </g>
            ))}
            <line className="grid-line" x1={right} x2={right} y1={top} y2={bottom} />
            {sources.map((source, index) => segments.map((segment) => (
              <path className="mix-area" key={`${source.key}-${segment[0].start}`} d={areaPath(segment, index, x, y)} fill={source.color} />
            )))}
            {sideLabels && labels.map(({ key, name, color, anchor }, index) => (
              <g key={key}>
                <path className="leader" d={`M${lineStart + 2},${anchor} H${right + 7} L${right + 14},${labelPositions[index]} H${right + 19}`} stroke={color} />
                <circle cx={right + 25} cy={labelPositions[index]} r={3.5} fill={color} />
                <text className="series-label" x={right + 34} y={labelPositions[index]} dominantBaseline="middle">{name}</text>
              </g>
            ))}
            {active && <line className="inspect-line" x1={activeX} x2={activeX} y1={top} y2={bottom} />}
          </svg>
        )}
        {active && (
          <div className="chart-tooltip" role="status" style={{
            left: Math.max(8, Math.min(activeX + 16, width - 248)),
          }}>
            <p>{slotLabel.format(active.from)}</p>
            <dl>
              {labels.map(({ key, name, color }) => {
                const share = active.percentageBySource[key];
                return (
                  <div key={key}>
                    <dt><span className="swatch" style={{ backgroundColor: color }} />{name}</dt>
                    <dd>{share === undefined ? '—' : `${percentageLabel.format(share)}%`}</dd>
                  </div>
                );
              })}
            </dl>
          </div>
        )}
      </div>
      {!sideLabels && (
        <ul className="chart-legend" aria-label="Generation sources">
          {labels.map(({ key, name, color }) => (
            <li key={key}><span className="swatch" style={{ backgroundColor: color }} />{name}</li>
          ))}
        </ul>
      )}
      {hasGaps && <p className="chart-note">Blank sections indicate unavailable data.</p>}
    </>
  );
}
