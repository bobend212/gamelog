export const nonEmpty = (value: unknown) =>
  typeof value === "string" && value !== "" ? value : undefined;

export const positiveInt = (value: unknown) => {
  const number = Number(value);
  return Number.isInteger(number) && number > 0 ? number : undefined;
};

export const MY_SERVICES = "mine";

export type ProviderChoice = number | typeof MY_SERVICES;

export const providerChoice = (value: unknown): ProviderChoice | undefined =>
  value === MY_SERVICES ? MY_SERVICES : positiveInt(value);

export const providerParams = (provider: ProviderChoice | undefined) =>
  provider === MY_SERVICES ? { subscribed: true } : { provider };
