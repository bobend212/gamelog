export const nonEmpty = (value: unknown) =>
  typeof value === "string" && value !== "" ? value : undefined;

export const positiveInt = (value: unknown) => {
  const number = Number(value);
  return Number.isInteger(number) && number > 0 ? number : undefined;
};
