export type UserAddress = {
  street: string;
  city: string;
  zipCode: number | null;
  streetNumber: number | null;
};

export type UserInfo = {
  username: string;
  email: string;
  isAdmin?: boolean;
  firstName: string;
  lastName: string;
  phoneNumber: string;
  personalDataFilled?: boolean;
  address?: UserAddress | null;
};

export type ProfileUpdateRequest = {
  firstName: string;
  lastName: string;
  phoneNumber: string;
  address: {
    street: string;
    city: string;
    zipCode?: number;
    streetNumber?: number;
  };
};

export type UserProfileFormState = {
  username: string;
  email: string;
  firstName: string;
  lastName: string;
  phoneNumber: string;
  street: string;
  city: string;
  zipCode: string;
  streetNumber: string;
};

export function createEmptyUserProfileFormState(): UserProfileFormState {
  return {
    username: "",
    email: "",
    firstName: "",
    lastName: "",
    phoneNumber: "",
    street: "",
    city: "",
    zipCode: "",
    streetNumber: "",
  };
}

export function userInfoToFormState(userInfo: Partial<UserInfo> | null | undefined): UserProfileFormState {
  return {
    username: userInfo?.username ?? "",
    email: userInfo?.email ?? "",
    firstName: userInfo?.firstName ?? "",
    lastName: userInfo?.lastName ?? "",
    phoneNumber: userInfo?.phoneNumber ?? "",
    street: userInfo?.address?.street ?? "",
    city: userInfo?.address?.city ?? "",
    zipCode: userInfo?.address?.zipCode != null ? String(userInfo.address.zipCode) : "",
    streetNumber: userInfo?.address?.streetNumber != null ? String(userInfo.address.streetNumber) : "",
  };
}

export function formStateToProfileUpdateRequest(formState: UserProfileFormState): ProfileUpdateRequest {
  const zipCode = formState.zipCode.trim() === "" ? undefined : Number(formState.zipCode);
  const streetNumber = formState.streetNumber.trim() === "" ? undefined : Number(formState.streetNumber);

  return {
    firstName: formState.firstName,
    lastName: formState.lastName,
    phoneNumber: formState.phoneNumber,
    address: {
      street: formState.street,
      city: formState.city,
      ...(zipCode !== undefined ? { zipCode } : {}),
      ...(streetNumber !== undefined ? { streetNumber } : {}),
    },
  };
}

export function formatUserAddress(userInfo: Partial<UserInfo> | null | undefined): string {
  const streetNumber = userInfo?.address?.streetNumber;
  const zipCode = userInfo?.address?.zipCode;
  const parts = [
    streetNumber != null ? String(streetNumber) : "",
    userInfo?.address?.street ?? "",
    userInfo?.address?.city ?? "",
    zipCode != null ? String(zipCode) : "",
  ].filter(Boolean);

  return parts.join(", ");
}
