import { Star } from "lucide-react";

const stars = [1, 2, 3, 4, 5];

export function RatingInput({
  value,
  onChange,
  labelledBy,
  labelFor = (rating) => `Rate ${rating} of 5`,
}: {
  value: number | null;
  onChange: (rating: number) => void;
  labelledBy: string;
  labelFor?: (rating: number) => string;
}) {
  return (
    <fieldset aria-labelledby={labelledBy} className="min-w-0 flex">
      {stars.map((star) => {
        const fill = value == null ? 0 : value >= star ? 1 : value >= star - 0.5 ? 0.5 : 0;
        return (
          <span key={star} className="relative size-11">
            <Star
              className="absolute top-1.5 left-1.5 size-8 text-muted-foreground/40"
              strokeWidth={1.5}
              aria-hidden
            />
            <span
              className="absolute top-1.5 left-1.5 h-8 overflow-hidden"
              style={{ width: `${fill * 2}rem` }}
              aria-hidden
            >
              <Star className="size-8 fill-rating text-rating" strokeWidth={1.5} />
            </span>
            <button
              type="button"
              aria-label={labelFor(star - 0.5)}
              aria-pressed={value === star - 0.5}
              onClick={() => onChange(star - 0.5)}
              className="absolute inset-y-0 left-0 w-1/2 cursor-pointer rounded-l-md outline-ring focus-visible:outline-2"
            />
            <button
              type="button"
              aria-label={labelFor(star)}
              aria-pressed={value === star}
              onClick={() => onChange(star)}
              className="absolute inset-y-0 right-0 w-1/2 cursor-pointer rounded-r-md outline-ring focus-visible:outline-2"
            />
          </span>
        );
      })}
    </fieldset>
  );
}
